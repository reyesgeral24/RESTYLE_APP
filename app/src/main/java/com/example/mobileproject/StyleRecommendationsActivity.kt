package com.example.mobileproject

import  android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class StyleRecommendationsActivity : AppCompatActivity() {

    // Read the selected item and set up Style This Item.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_style_recommendations)

        val selectedName =
            intent.getStringExtra("name") ?: ""

        val selectedCategory =
            intent.getStringExtra("category") ?: ""

        val selectedStyle =
            intent.getStringExtra("style") ?: ""

        val selectedId =
            intent.getStringExtra("id")

        findViewById<TextView>(R.id.backToDetails)
            .setOnClickListener {
                finish()
            }

        findViewById<TextView>(R.id.selectedProductText)
            .text = "Complete your look with $selectedName"

        val selectedColor = intent.getStringExtra("color").orEmpty()
        val cognacPalette = listOf("Cream", "Beige", "White", "Black")
        val isCognacAccessory = selectedCategory.equals("Accessories", ignoreCase = true) &&
            selectedColor.trim().equals("Cognac", ignoreCase = true)

        // Score each item based on how its color goes with the selected item.
        fun paletteRank(item: ClothingItem): Int {
            return cognacPalette.indexOfFirst { it.equals(item.color.trim(), ignoreCase = true) }
                .takeIf { it >= 0 } ?: cognacPalette.size
        }

        // Choose and rank listings that could go with the selected item.
        fun recommendations(products: List<ClothingItem>): List<ClothingItem> {
            val compatible = products.filter { item ->
                // Skip the item the user already opened.
                item.id != selectedId &&
                    // Suggest pieces from a different category.
                    !item.category.equals(selectedCategory, ignoreCase = true) &&
                    // Match the same style, or allow an accessory from a different category.
                    (item.style.equals(selectedStyle, ignoreCase = true) ||
                        item.category.equals("Accessories", ignoreCase = true)) &&
                    // For a cognac accessory, only allow shoes in the four palette colors.
                    (!isCognacAccessory || !item.category.equals("Shoes", ignoreCase = true) ||
                        paletteRank(item) < cognacPalette.size)
            }
            // For a cognac accessory, show cream, beige, white, and black first, in that order.
            return if (isCognacAccessory) compatible.sortedBy(::paletteRank) else compatible
        }

        val recyclerView =
            findViewById<RecyclerView>(
                R.id.recommendationsRecyclerView
            )

        recyclerView.layoutManager =
            GridLayoutManager(this, 2)

        val adapter =
            ClothingAdapter(recommendations(MarketplaceListings.sampleProducts)) { item ->

                val detailsIntent = Intent(
                    this,
                    ProductDetailsActivity::class.java
                )

                detailsIntent.putExtra("id", item.id)
                detailsIntent.putExtra("sellerUid", item.sellerUid)
                detailsIntent.putExtra("image", item.image)
                detailsIntent.putExtra("videoPath", item.videoPath)
                detailsIntent.putExtra("name", item.name)
                detailsIntent.putExtra("price", item.price)
                detailsIntent.putExtra("size", item.size)
                detailsIntent.putExtra("category", item.category)
                detailsIntent.putExtra("color", item.color)
                detailsIntent.putExtra("style", item.style)
                detailsIntent.putExtra("condition", item.condition)
                detailsIntent.putExtra("description", item.description)
                detailsIntent.putExtra("seller", item.seller)
                detailsIntent.putExtra("imageResId", item.imageResId)

                startActivity(detailsIntent)
            }

        recyclerView.adapter = adapter
        val emptyText = findViewById<TextView>(R.id.emptyRecommendationsText)
        // Show the suggested items in the product grid.
        fun show(products: List<ClothingItem>) {
            val matches = recommendations(products)
            adapter.updateItems(matches)
            emptyText.visibility = if (matches.isEmpty()) View.VISIBLE else View.GONE
        }

        show(MarketplaceListings.sampleProducts)
        MarketplaceListings.loadCatalog().addOnCompleteListener(this) { task ->
            if (task.isSuccessful) {
                show((task.result + MarketplaceListings.sampleProducts).distinctBy { it.id })
            } else {
                android.widget.Toast.makeText(this, "Could not load published listings.", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
}
