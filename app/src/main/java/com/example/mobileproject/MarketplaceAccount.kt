package com.example.mobileproject

import android.content.Context
import android.content.pm.ApplicationInfo
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

object MarketplaceAccount {
    data class CartEntry(val item: ClothingItem, val quantity: Int)

    private val database get() = FirebaseFirestore.getInstance()
    private val uid get() = FirebaseAuth.getInstance().currentUser?.uid
    // Use the signed-in user's ID to find their records in Firestore.
    private fun userCollection(name: String, operation: (CollectionReference) -> Task<Void>): Task<Void> {
        val owner = uid ?: return Tasks.forException(IllegalStateException("Sign in required"))
        return operation(database.collection("users").document(owner).collection(name))
    }

    private fun usesLocalFavorite(context: Context, id: String): Boolean =
        uid == null && context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0 &&
            MarketplaceListings.sampleProducts.any { it.id == id }

    private fun demoFavorites(context: Context) =
        context.getSharedPreferences("demo_favorites_${uid ?: "guest"}", Context.MODE_PRIVATE)

    fun localFavorites(context: Context): List<ClothingItem> =
        MarketplaceListings.sampleProducts.filter {
            usesLocalFavorite(context, it.id) && demoFavorites(context).getBoolean(it.id, false)
        }

    // Read the saved item IDs, then load the matching listings.
    fun loadFavorites(context: Context): Task<List<ClothingItem>> {
        val owner = uid ?: return Tasks.forResult(localFavorites(context))
        return database.collection("users").document(owner).collection("favorites").get()
            .onSuccessTask { snapshot ->
                val remoteIds = snapshot.documents.map { it.id }.filterNot { usesLocalFavorite(context, it) }
                MarketplaceListings.loadProducts(remoteIds).onSuccessTask {
                    Tasks.forResult(localFavorites(context) + it)
                }
            }
    }

    fun isFavorite(context: Context, id: String): Task<Boolean> {
        if (usesLocalFavorite(context, id)) {
            return Tasks.forResult(demoFavorites(context).getBoolean(id, false))
        }
        val owner = uid ?: return Tasks.forResult(false)
        return database.collection("users").document(owner).collection("favorites").document(id).get()
            .onSuccessTask { Tasks.forResult(it.exists()) }
    }

    // Save the item when the heart is selected or remove it when it is cleared.
    fun setFavorite(context: Context, id: String, saved: Boolean): Task<Void> {
        if (usesLocalFavorite(context, id)) {
            demoFavorites(context).edit().putBoolean(id, saved).apply()
            return Tasks.forResult(null)
        }
        return userCollection("favorites") { collection ->
            // Use the listing ID as the document ID so each account has one entry per listing.
            val document = collection.document(id)
            if (saved) document.set(mapOf("savedAt" to FieldValue.serverTimestamp())) else document.delete()
        }
    }

    // Load the items in the shopping bag and their quantities.
    fun loadCart(): Task<List<CartEntry>> {
        val owner = uid ?: return Tasks.forResult(emptyList())
        return database.collection("users").document(owner).collection("cart").get()
            .onSuccessTask { snapshot ->
                val quantities = snapshot.documents.mapNotNull { document ->
                    val quantity = document.getLong("quantity") ?: return@mapNotNull null
                    if (quantity !in 1L..99L) return@mapNotNull null
                    document.id to quantity.toInt()
                }.toMap()
                MarketplaceListings.loadProducts(quantities.keys.toList()).onSuccessTask { products ->
                    Tasks.forResult(products.map { CartEntry(it, quantities.getValue(it.id)) })
                }
            }
    }

    // Read and update the quantity together so changes do not overwrite each other.
    fun changeQuantity(id: String, change: Int): Task<Void> = userCollection("cart") { collection ->
        val document = collection.document(id)
        // Read and update the cart quantity in the same Firestore transaction.
        database.runTransaction<Void> { transaction ->
            val current = transaction.get(document).getLong("quantity") ?: 0L
            val next = (current + change).coerceAtMost(99L)
            if (next <= 0) transaction.delete(document)
            else transaction.set(document, mapOf("quantity" to next))
            null
        }
    }

    // Delete this item from the user's shopping bag.
    fun removeFromCart(id: String): Task<Void> = userCollection("cart") { it.document(id).delete() }

    // Save a purchase request. For bag checkout, update the bag in the same transaction.
    fun requestPurchase(
        entries: List<CartEntry>,
        buyerName: String,
        buyerEmail: String,
        fromCart: Boolean
    ): Task<Void> {
        val owner = uid ?: return Tasks.forException(IllegalStateException("Sign in required"))
        val user = database.collection("users").document(owner)
        val request = user.collection("purchaseRequests").document()
        return database.runTransaction<Void> { transaction ->
            val cartDocuments = if (fromCart) {
                entries.map { entry ->
                    val document = user.collection("cart").document(entry.item.id)
                    check(transaction.get(document).getLong("quantity") == entry.quantity.toLong()) {
                        "Cart quantities changed"
                    }
                    document
                }
            } else emptyList()
            transaction.set(request, mapOf(
                "buyerUid" to owner,
                "buyerName" to buyerName,
                "buyerEmail" to buyerEmail,
                "items" to entries.map { entry ->
                    mapOf("productId" to entry.item.id, "quantity" to entry.quantity)
                },
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp()
            ))
            cartDocuments.forEach { transaction.delete(it) }
            null
        }
    }
}
