package com.example.mobileproject

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

object MarketplaceListings {
    private val listings get() = FirebaseFirestore.getInstance().collection("clothing")

    val sampleProducts = listOf(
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

    fun loadCatalog(): Task<List<ClothingItem>> =
        listings.get().continueWith { task ->
            task.result.documents.mapNotNull(::readListing)
        }

    fun loadProducts(ids: List<String>): Task<List<ClothingItem>> {
        val samples = sampleProducts.associateBy { it.id }
        val reads = ids.map { id ->
            val sample = samples[id]
            if (sample != null) Tasks.forResult<ClothingItem?>(sample)
            else listings.document(id).get().onSuccessTask { Tasks.forResult(readListing(it)) }
        }
        return Tasks.whenAllSuccess<ClothingItem?>(reads).onSuccessTask {
            Tasks.forResult(it.filterNotNull())
        }
    }

    fun loadForSeller(uid: String): Task<List<ClothingItem>> =
        listings.whereEqualTo("sellerUid", uid).get().continueWith { task ->
            task.result.documents.mapNotNull(::readListing)
        }

    fun publish(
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
        video: Uri?
    ): Task<Void> {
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
        val listingFields = fields + ("image" to image)
        if (video == null) return listing.set(listingFields)

        val path = "listing-videos/$sellerUid/${listing.id}"
        val storage = FirebaseStorage.getInstance().apply { maxUploadRetryTimeMillis = 15_000 }
        val file = storage.reference.child(path)
        val metadata = StorageMetadata.Builder().setContentType("video/mp4").build()
        return file.putFile(video, metadata).onSuccessTask {
            listing.set(listingFields + ("videoPath" to path))
                .addOnFailureListener { file.delete() }
        }
    }

    private fun readListing(document: DocumentSnapshot): ClothingItem? {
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
