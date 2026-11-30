
package com.example.mobileproject

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class ProfileActivity : AppCompatActivity() {

    private var myListings: List<ClothingItem>? = null
    private lateinit var listingCount: TextView
    private lateinit var savedCount: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        listingCount = findViewById(R.id.profileListingCount)
        savedCount = findViewById(R.id.profileSavedCount)

        findViewById<TextView>(R.id.profileBackButton)
            .setOnClickListener {
                finish()
            }

        findViewById<TextView>(R.id.profileMyListings)
            .setOnClickListener {

                val listings = myListings ?: run {
                    Toast.makeText(this, "Your listings are currently unavailable.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val message = if (listings.isEmpty()) {
                    "You haven't published any items yet."
                } else {
                    listings.joinToString("\n\n") { item ->
                        "${item.name} — $%.2f CAD".format(item.price)
                    }
                }

                AlertDialog.Builder(this)
                    .setTitle("My Listings")
                    .setMessage(message)
                    .setPositiveButton("OK", null)
                    .setNeutralButton("Sell an Item") { _, _ ->
                        startActivity(
                            Intent(this, SellActivity::class.java)
                        )
                    }
                    .show()
            }

        findViewById<TextView>(R.id.profileSavedItems)
            .setOnClickListener {
                startActivity(
                    Intent(this, SavedActivity::class.java)
                )
            }

        findViewById<TextView>(R.id.profileShoppingBag)
            .setOnClickListener {
                startActivity(
                    Intent(this, CartActivity::class.java)
                )
            }

        findViewById<TextView>(R.id.profileMessages).setOnClickListener {
            showMessages()
        }

        findViewById<TextView>(R.id.profileAbout)
            .setOnClickListener {
                AlertDialog.Builder(this)
                    .setTitle("About RESTYLE")
                    .setMessage(
                        "RESTYLE is a secondhand fashion marketplace " +
                                "designed to help people discover, sell, and " +
                                "give pre-loved clothing a new life.\n\n" +
                                "Great pieces deserve a second life."
                    )
                    .setPositiveButton("Close", null)
                    .show()
            }
    }

    private fun showMessages() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val conversations = FirebaseFirestore.getInstance().collection("conversations")
        val buying = conversations.whereEqualTo("buyerUid", uid).get()
        val selling = conversations.whereEqualTo("sellerUid", uid).get()
        Tasks.whenAll(buying, selling).addOnCompleteListener(this) { queries ->
            if (!queries.isSuccessful) {
                Toast.makeText(this, "Could not load your conversations.", Toast.LENGTH_SHORT).show()
                return@addOnCompleteListener
            }
            val documents = (buying.result.documents + selling.result.documents)
                .sortedByDescending { it.getTimestamp("createdAt") }
            val listingIds = documents.mapNotNull { it.getString("listingId") }.distinct()
            if (documents.isEmpty()) {
                AlertDialog.Builder(this).setTitle("Messages")
                    .setMessage("You don't have any conversations yet.")
                    .setPositiveButton("OK", null).show()
                return@addOnCompleteListener
            }
            MarketplaceListings.loadProducts(listingIds).addOnCompleteListener(this) { result ->
                val products = if (result.isSuccessful) result.result.associateBy { it.id } else emptyMap()
                val titles = documents.map { document ->
                    val item = products[document.getString("listingId")]
                    val role = if (document.getString("sellerUid") == uid) "Buyer" else "Seller"
                    "${item?.name ?: "Listing"} · $role"
                }.toTypedArray()
                AlertDialog.Builder(this).setTitle("Messages").setItems(titles) { _, index ->
                    val document = documents[index]
                    val item = products[document.getString("listingId")]
                    val isSeller = document.getString("sellerUid") == uid
                    startActivity(Intent(this, ContactSellerActivity::class.java).apply {
                        putExtra("conversationId", document.id)
                        putExtra("seller", if (isSeller) "Buyer" else item?.seller ?: "Seller")
                        putExtra("name", item?.name ?: "Listing")
                        if (item != null) {
                            putExtra("price", item.price)
                            putExtra("image", item.image)
                            putExtra("imageResId", item.imageResId)
                        }
                    })
                }.setNegativeButton("Close", null).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()

        val user = FirebaseAuth.getInstance().currentUser
        findViewById<TextView>(R.id.profileName).text =
            user?.displayName?.takeIf { it.isNotBlank() }
                ?: if (user == null) "Guest" else "RESTYLE member"
        findViewById<TextView>(R.id.profileEmail).text = user?.email.orEmpty()

        myListings = null
        listingCount.text = "—"
        if (user != null) {
            MarketplaceListings.loadForSeller(user.uid).addOnCompleteListener(this) { task ->
                if (FirebaseAuth.getInstance().currentUser?.uid != user.uid) return@addOnCompleteListener
                if (task.isSuccessful) {
                    myListings = task.result
                    listingCount.text = task.result.size.toString()
                } else {
                    Toast.makeText(this, "Could not load your listings.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        savedCount.text = "—"
        MarketplaceAccount.loadFavorites(this).addOnCompleteListener(this) { task ->
            if (FirebaseAuth.getInstance().currentUser?.uid == user?.uid && task.isSuccessful) {
                savedCount.text = task.result.size.toString()
            }
        }
    }
}
