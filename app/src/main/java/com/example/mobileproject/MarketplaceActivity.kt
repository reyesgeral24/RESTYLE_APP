
package com.example.mobileproject

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class  MarketplaceActivity : AppCompatActivity() {

    private var remoteProducts = emptyList<ClothingItem>()
    private var selectedCategory = "All"
    private lateinit var adapter: ClothingAdapter
    private lateinit var searchEditText: EditText
    private lateinit var categoryButtons: Map<String, Button>

    // Set up the product grid, search box, category buttons, and navigation.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_marketplace)

        val recyclerView =
            findViewById<RecyclerView>(R.id.clothingRecyclerView)

        recyclerView.layoutManager =
            GridLayoutManager(this, 2)

        adapter = ClothingAdapter(getAllProducts()) { item ->
            openProductDetails(item)
        }

        recyclerView.adapter = adapter

        searchEditText = findViewById(R.id.searchEditText)

        categoryButtons = mapOf(
            "All" to findViewById(R.id.filterAll),
            "Tops" to findViewById(R.id.filterTops),
            "Bottoms" to findViewById(R.id.filterBottoms),
            "Outerwear" to findViewById(R.id.filterOuterwear),
            "Accessories" to findViewById(R.id.filterAccessories),
            "Dresses" to findViewById(R.id.filterDresses),
            "Shoes" to findViewById(R.id.filterShoes)
        )

        categoryButtons.forEach { (category, _) ->
            categoryButtons[category]?.setOnClickListener {
                selectedCategory = category
                updateCategoryButtons()
                applyFilters()
            }
        }

        searchEditText.addTextChangedListener(
            object : TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    applyFilters()
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {}
            }
        )

        findViewById<View>(R.id.headerFavorites)
            .setOnClickListener {
                startActivity(
                    Intent(this, SavedActivity::class.java)
                )
            }

        findViewById<View>(R.id.headerCart)
            .setOnClickListener {
                startActivity(
                    Intent(this, CartActivity::class.java)
                )
            }

        findViewById<View>(R.id.navHome)
            .setOnClickListener {
                selectedCategory = "All"
                searchEditText.setText("")
                updateCategoryButtons()
                applyFilters()
            }

        findViewById<View>(R.id.navSell)
            .setOnClickListener {
                startActivity(
                    Intent(this, SellActivity::class.java)
                )
            }

        findViewById<View>(R.id.navMap).setOnClickListener {
            startActivity(Intent(this, MapsActivity::class.java))
        }

        findViewById<View>(R.id.navSaved)
            .setOnClickListener {
                startActivity(
                    Intent(this, SavedActivity::class.java)
                )
            }

        findViewById<View>(R.id.navProfile)
            .setOnClickListener {
                startActivity(
                    Intent(this, ProfileActivity::class.java)
                )
            }

        updateCategoryButtons()
    }

    // Refresh the marketplace when the user returns to this screen.
    override fun onResume() {
        super.onResume()

        MarketplaceListings.loadCatalog().addOnCompleteListener(this) { task ->
            if (task.isSuccessful) {
                remoteProducts = task.result
                applyFilters()
            } else {
                Toast.makeText(this, "Could not load marketplace listings.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Return the current list of products available for browsing.
    private fun getAllProducts(): List<ClothingItem> {
        return (remoteProducts + MarketplaceListings.sampleProducts).distinctBy { it.id }
    }

    // Keep items that match the selected category and search text, then update the grid.
    private fun applyFilters() {
        val query =
            searchEditText.text.toString().trim()

        val filtered = getAllProducts().filter { item ->

            val matchesCategory =
                selectedCategory == "All" ||
                        item.category == selectedCategory

            val matchesSearch =
                item.name.contains(query, ignoreCase = true) ||
                        item.color.contains(query, ignoreCase = true) ||
                        item.style.contains(query, ignoreCase = true) ||
                        item.category.contains(query, ignoreCase = true) ||
                        item.description.contains(query, ignoreCase = true)

            matchesCategory && matchesSearch
        }

        adapter.updateItems(filtered)
    }

    // Highlight the selected category.
    private fun updateCategoryButtons() {
        categoryButtons.forEach { (category, button) ->

            val color = if (category == selectedCategory) {
                "#B89B5E"
            } else {
                "#EEE6D6"
            }

            button.backgroundTintList =
                ColorStateList.valueOf(
                    Color.parseColor(color)
                )
        }
    }

    // Send the selected item's details to the screen that shows it.
    private fun openProductDetails(item: ClothingItem) {
        val intent = Intent(
            this,
            ProductDetailsActivity::class.java
        )

        // Pass the selected listing fields to the detail screen as Intent extras.
        intent.putExtra("id", item.id)
        intent.putExtra("sellerUid", item.sellerUid)
        intent.putExtra("image", item.image)
        intent.putExtra("videoPath", item.videoPath)
        intent.putExtra("name", item.name)
        intent.putExtra("price", item.price)
        intent.putExtra("size", item.size)
        intent.putExtra("category", item.category)
        intent.putExtra("color", item.color)
        intent.putExtra("style", item.style)
        intent.putExtra("condition", item.condition)
        intent.putExtra("description", item.description)
        intent.putExtra("seller", item.seller)
        intent.putExtra("imageResId", item.imageResId)

        startActivity(intent)
    }
}
