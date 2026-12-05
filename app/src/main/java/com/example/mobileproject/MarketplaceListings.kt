package com.example.mobileproject

import android.content.Context
import android.net.Uri
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

object MarketplaceListings {
    private val listings get() = FirebaseFirestore.getInstance().collection("clothing")

    private val bundledProducts = listOf(
        ClothingItem(
            "demo-striped-blouse", "Striped Blouse", 22.0, "S",
            "Tops", "Gray", "Formal", "Like New",
            "Light blouse with fine vertical stripes and loose sleeves.",
            "RESTYLE Demo", R.drawable.demo_striped_blouse
        ),
        ClothingItem(
            "demo-brown-trousers", "Brown Tailored Trousers", 34.0, "M",
            "Bottoms", "Brown", "Formal", "Like New",
            "Wide-leg brown trousers. Pair with a striped blouse or cream blazer.",
            "RESTYLE Demo", R.drawable.demo_brown_trousers
        ),
        ClothingItem(
            "demo-cognac-bag", "Cognac Top-Handle Bag", 32.0, "One Size",
            "Accessories", "Cognac", "Formal", "Like New",
            "Structured cognac bag with a top handle, shoulder strap and gold-tone clasp. Pairs with cream tailoring.",
            "RESTYLE Demo", R.drawable.demo_cognac_bag
        ),
        ClothingItem(
            "demo-white-hoodie", "White Hoodie", 26.0, "M",
            "Tops", "White", "Casual", "Like New",
            "White pullover hoodie with a relaxed fit and a front pocket.",
            "RESTYLE Demo", R.drawable.demo_white_hoodie
        ),
        ClothingItem(
            "demo-blue-trousers", "Brown Lace-Up Dress Shoes", 31.0, "US 9",
            "Shoes", "Brown", "Formal", "Like New",
            "Brown lace-up dress shoes with stitched panels, shown with blue trousers.",
            "RESTYLE Demo", R.drawable.demo_blue_trousers
        ),
        ClothingItem(
            "sample-1", "Black Trousers", 25.0, "M",
            "Bottoms", "Black", "Formal", "Like New",
            "Formal trousers in excellent condition.",
            "Seller A", R.drawable.black_trousers_product
        ),
        ClothingItem(
            "demo-event-dress", "White Event Dress", 45.0, "S",
            "Dresses", "White", "Formal", "Like New",
            "Fitted white dress with slim straps and horizontal seam details. Pair it with beige heels and a burgundy bag.",
            "RESTYLE Demo", R.drawable.demo_event_dress
        ),
        ClothingItem(
            "demo-burgundy-bag", "Burgundy Shoulder Bag", 28.0, "One Size",
            "Accessories", "Burgundy", "Formal", "Like New",
            "Compact shoulder bag with a croc-effect finish and gold-tone clasp. Adds contrast to a white dress.",
            "RESTYLE Demo", R.drawable.demo_burgundy_bag
        ),
        ClothingItem(
            "sample-2", "White Blouse", 18.0, "S",
            "Tops", "White", "Formal", "Good",
            "Elegant white blouse with a draped neckline.",
            "Seller B", R.drawable.white_blouse_product
        ),
        ClothingItem(
            "demo-rust-pants", "Rust Straight-Leg Pants", 27.0, "S",
            "Bottoms", "Rust", "Casual", "Like New",
            "High-waisted rust pants with a straight leg. Pair with a white top.",
            "RESTYLE Demo", R.drawable.demo_rust_pants
        ),
        ClothingItem(
            "demo-short-sleeve-shirt", "Light Short-Sleeve Shirt", 20.0, "M",
            "Tops", "Light Gray", "Casual", "Like New",
            "Short-sleeve button-up with a collar and an easy fit.",
            "RESTYLE Demo", R.drawable.demo_short_sleeve_shirt
        ),
        ClothingItem(
            "sample-3", "Denim Jacket", 30.0, "M",
            "Outerwear", "Blue", "Casual", "Like New",
            "Classic denim jacket in excellent condition.",
            "Seller C", R.drawable.denim_jacket_product
        ),
        ClothingItem(
            "demo-white-sweatshirt", "White Crewneck Sweatshirt", 24.0, "M",
            "Tops", "White", "Casual", "Like New",
            "Plain white crewneck sweatshirt with ribbed cuffs.",
            "RESTYLE Demo", R.drawable.demo_white_sweatshirt
        ),
        ClothingItem(
            "demo-beige-heels", "Beige Block-Heel Sandals", 30.0, "US 7",
            "Shoes", "Beige", "Formal", "Like New",
            "Beige sandals with slim straps and a wide block heel. Wear them with a white event dress or a cream trouser suit.",
            "RESTYLE Demo", R.drawable.demo_beige_heels
        ),
        ClothingItem(
            "sample-4", "Black Handbag", 20.0, "One Size",
            "Accessories", "Black", "Formal", "Good",
            "Elegant black handbag with gold details.",
            "Seller D", R.drawable.black_handbag_product
        ),
        ClothingItem(
            "demo-graphic-tee", "White Graphic Tee", 16.0, "M",
            "Tops", "White", "Casual", "Like New",
            "White short-sleeve tee with a green graphic across the chest.",
            "RESTYLE Demo", R.drawable.demo_graphic_tee
        ),
        ClothingItem(
            "demo-cream-suit", "Cream Trouser Suit", 65.0, "M",
            "Outerwear", "Cream", "Formal", "Like New",
            "Cream blazer with contrasting lapels and matching trousers. Style it with a cognac bag and beige heels.",
            "RESTYLE Demo", R.drawable.demo_cream_suit
        )
    )

    private val hannahImportIds = setOf(
        "demo-event-dress", "demo-burgundy-bag", "sample-2",
        "demo-rust-pants", "demo-short-sleeve-shirt", "sample-3"
    )
    @Volatile private var removedIds = emptySet<String>()
    val sampleProducts get() = bundledProducts.filterNot { it.id in removedIds }

    // Count the sample listings available for this account to import.
    internal fun importListingCount(context: android.content.Context): Int {
        if (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE == 0) return 0
        val email = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email
        return when {
            email.equals("hannah.albi@gmail.com", ignoreCase = true) -> hannahImportIds.size
            email.equals("geral27@gmail.com", ignoreCase = true) -> bundledProducts.size - hannahImportIds.size
            else -> 0
        }
    }

    // Save the assigned sample listings using fixed IDs to avoid duplicates.
    internal fun importListings(context: android.content.Context): Task<Int> {
        val user = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        if (user == null || importListingCount(context) == 0) {
            return Tasks.forException(IllegalStateException("Sign in with one of the two test accounts"))
        }
        val isHannah = user.email.equals("hannah.albi@gmail.com", ignoreCase = true)
        val products = bundledProducts.filter { (it.id in hannahImportIds) == isHannah }
        val productIds = products.map { it.id }.toSet()
        // Save the clip off the UI thread before writing the listing fields to Firestore.
        return Tasks.call(photoWorker) {
            products.associate { item ->
                item.id to encodeBundledListingPhoto(context.resources, item.imageResId)
            }
        }.onSuccessTask { photos ->
            listings.whereIn("name", products.map { it.name })
                .get(com.google.firebase.firestore.Source.SERVER).onSuccessTask { matches ->
                    check(matches.documents.none { it.id !in productIds }) {
                        "An imported product already exists under a different listing ID"
                    }
                    FirebaseFirestore.getInstance().runTransaction { transaction ->
                        check(com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid == user.uid) {
                            "The active account changed"
                        }
                        val existing = products.associateWith { transaction.get(listings.document(it.id)) }
                        existing.forEach { (item, snapshot) ->
                            if (snapshot.exists()) {
                                check(snapshot.getString("sellerUid") == user.uid &&
                                    snapshot.getString("name") == item.name) {
                                    "Listing ID already in use: ${item.id}"
                                }
                            }
                        }
                        val missing = existing.filterValues { !it.exists() }.keys
                        missing.forEach { item ->
                            transaction.set(listings.document(item.id), mapOf(
                                "name" to item.name,
                                "price" to item.price,
                                "size" to item.size,
                                "category" to item.category,
                                "color" to item.color,
                                "style" to item.style,
                                "condition" to item.condition,
                                "description" to item.description,
                                "sellerUid" to user.uid,
                                "seller" to (user.displayName?.takeIf { it.isNotBlank() } ?: if (isHannah) "Hannah" else "Geraline"),
                                "image" to photos.getValue(item.id),
                                "city" to "Toronto",
                                "createdAt" to FieldValue.serverTimestamp()
                            ))
                        }
                        missing.size
                    }
                }
        }
    }

    // Load the marketplace listings and track which ones were removed.
    fun loadCatalog(): Task<List<ClothingItem>> =
        listings.get().continueWith { task ->
            removedIds = task.result.documents.filter { it.getBoolean("removed") == true }.map { it.id }.toSet()
            task.result.documents.mapNotNull(::readListing)
        }

    // Find listings by ID for screens such as Saved and Shopping Bag.
    fun loadProducts(ids: List<String>): Task<List<ClothingItem>> {
        val samples = sampleProducts.associateBy { it.id }
        val reads = ids.map { id ->
            listings.document(id).get().onSuccessTask { Tasks.forResult(if (it.exists()) readListing(it) else samples[id]) }
        }
        return Tasks.whenAllSuccess<ClothingItem?>(reads).onSuccessTask {
            Tasks.forResult(it.filterNotNull())
        }
    }

    // Find listings that belong to this seller.
    fun loadForSeller(uid: String): Task<List<ClothingItem>> =
        listings.whereEqualTo("sellerUid", uid).get().continueWith { task ->
            task.result.documents.mapNotNull(::readListing)
        }

    // Update the item's name, price, and description in Firestore.
    fun editListing(id: String, name: String, price: Double, description: String): Task<Void> =
        listings.document(id).update(mapOf("name" to name, "price" to price, "description" to description))

    // Mark the listing as removed so it disappears from the catalog.
    fun removeListing(id: String): Task<Void> =
        listings.document(id).update("removed", true)

    // Save the listing and photo in Firestore. If there is a video, save it on this device first.
    fun publish(
        context: Context,
        name: String,
        price: Double,
        size: String,
        category: String,
        condition: String,
        style: String,
        description: String,
        sellerUid: String,
        sellerName: String,
        image: String,
        video: Uri?,
        city: String
    ): Task<Void> {
        // Use the same Firestore document ID to identify the listing and its local video.
        val listing = listings.document()
        val fields = mapOf(
            "name" to name,
            "price" to price,
            "size" to size,
            "category" to category,
            "color" to "Unspecified",
            "condition" to condition,
            "style" to style,
            "description" to description,
            "sellerUid" to sellerUid,
            "seller" to sellerName,
            "createdAt" to FieldValue.serverTimestamp()
        )
        val listingFields = fields + mapOf("image" to image, "city" to city)
        if (video == null) return listing.set(listingFields)

        val appContext = context.applicationContext
        return Tasks.call(photoWorker) {

            // If the listing includes a video, LocalListingVideos.save keeps the clip on the device.
            // SQLite stores the file name so RESTYLE can find the video later.
            LocalListingVideos(appContext).use { it.save(listing.id, sellerUid, video) }
        }.onSuccessTask {
            // Clean up the local copy if the Firestore write fails.
            listing.set(listingFields).addOnFailureListener {
                photoWorker.execute {
                    LocalListingVideos(appContext).use { it.remove(listing.id) }
                }
            }
        }
    }

    // Turn a Firestore document into a listing the app can display.
    private fun readListing(document: DocumentSnapshot): ClothingItem? {
        if (document.getBoolean("removed") == true) return null
        val fields = document.data ?: return null
        val name = fields["name"] as? String ?: return null
        val price = (fields["price"] as? Number)?.toDouble() ?: return null
        if (name.isBlank() || !price.isFinite() || price <= 0) return null
        return ClothingItem(
            id = document.id,
            name = name,
            price = price,
            size = (fields["size"] as? String).orEmpty(),
            category = (fields["category"] as? String).orEmpty(),
            color = (fields["color"] as? String).orEmpty(),
            style = (fields["style"] as? String).orEmpty(),
            condition = (fields["condition"] as? String).orEmpty(),
            description = (fields["description"] as? String).orEmpty(),
            seller = fields["seller"] as? String ?: "RESTYLE seller",
            imageResId = R.drawable.ic_launcher_foreground,
            sellerUid = fields["sellerUid"] as? String,
            image = fields["image"] as? String,
            videoPath = fields["videoPath"] as? String
        )
    }
}
