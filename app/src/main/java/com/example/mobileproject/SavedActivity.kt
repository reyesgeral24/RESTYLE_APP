
package com.example.mobileproject

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class SavedActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var savedCount: TextView
    private lateinit var emptyText: TextView

    // Set up the Saved screen and its navigation.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_saved)

        recyclerView =
            findViewById(R.id.savedRecyclerView)

        savedCount =
            findViewById(R.id.savedCount)

        emptyText =
            findViewById(R.id.savedEmptyText)

        recyclerView.layoutManager =
            GridLayoutManager(this, 2)

        findViewById<TextView>(R.id.savedBackButton)
            .setOnClickListener {
                finish()
            }
    }

    // Reload the saved items when the user returns.
    override fun onResume() {
        super.onResume()
        displaySavedItems(MarketplaceAccount.localFavorites(this))
        MarketplaceAccount.loadFavorites(this).addOnCompleteListener(this) { task ->
            if (task.isSuccessful) displaySavedItems(task.result)
            else Toast.makeText(this, "Could not load saved items.", Toast.LENGTH_SHORT).show()
        }
    }

    // Show saved items in the grid and open the selected item's full details.
    private fun displaySavedItems(items: List<ClothingItem>) {

        savedCount.text =
            "${items.size} saved item(s)"

        emptyText.visibility =
            if (items.isEmpty()) View.VISIBLE
            else View.GONE

        recyclerView.adapter =
            ClothingAdapter(items) { selectedItem ->

                val detailsIntent = Intent(
                    this,
                    ProductDetailsActivity::class.java
                )

                detailsIntent.putExtra("id", selectedItem.id)
                detailsIntent.putExtra("sellerUid", selectedItem.sellerUid)
                detailsIntent.putExtra("image", selectedItem.image)
                detailsIntent.putExtra("videoPath", selectedItem.videoPath)
                detailsIntent.putExtra("name", selectedItem.name)
                detailsIntent.putExtra("price", selectedItem.price)
                detailsIntent.putExtra("size", selectedItem.size)
                detailsIntent.putExtra("category", selectedItem.category)
                detailsIntent.putExtra("color", selectedItem.color)
                detailsIntent.putExtra("style", selectedItem.style)
                detailsIntent.putExtra("condition", selectedItem.condition)
                detailsIntent.putExtra("description", selectedItem.description)
                detailsIntent.putExtra("seller", selectedItem.seller)
                detailsIntent.putExtra(
                    "imageResId",
                    selectedItem.imageResId
                )

                startActivity(detailsIntent)
            }
    }
}
