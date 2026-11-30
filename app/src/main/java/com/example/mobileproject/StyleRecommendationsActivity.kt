package com.example.mobileproject

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class StyleRecommendationsActivity : AppCompatActivity() {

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

        fun paletteRank(item: ClothingItem): Int {
            return cognacPalette.indexOfFirst { it.equals(item.color.trim(), ignoreCase = true) }
                .takeIf { it >= 0 } ?: cognacPalette.size
        }

        fun recommendations(products: List<ClothingItem>): List<ClothingItem> {
            val compatible = products.filter { item ->
                item.id != selectedId &&
                    !item.category.equals(selectedCategory, ignoreCase = true) &&
                    (item.style.equals(selectedStyle, ignoreCase = true) ||
                        item.category.equals("Accessories", ignoreCase = true)) &&
                    (!isCognacAccessory || !item.category.equals("Shoes", ignoreCase = true) ||
                        paletteRank(item) < cognacPalette.size)
            }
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
        fun show(products: List<ClothingItem>) {
            val matches = recommendations(products)
            adapter.updateItems(matches)
            emptyText.visibility = if (matches.isEmpty()) View.VISIBLE else View.GONE
        }

        show(MarketplaceListings.sampleProducts)
        MarketplaceListings.loadCatalog().addOnCompleteListener(this) { task ->
            if (task.isSuccessful) {
                show(MarketplaceListings.sampleProducts + task.result)
            } else {
                android.widget.Toast.makeText(this, "Could not load published listings.", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
}
