
package com.example.mobileproject

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.android.gms.tasks.Task
import androidx.appcompat.app.AppCompatActivity

class CartActivity : AppCompatActivity() {

    private lateinit var itemsContainer: LinearLayout
    private lateinit var emptyText: TextView
    private lateinit var itemCount: TextView
    private lateinit var subtotalText: TextView
    private lateinit var summary: LinearLayout
    private lateinit var checkoutButton: Button

    // Connect the shopping bag controls to navigation and cart actions.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        itemsContainer = findViewById(R.id.cartItemsContainer)
        emptyText = findViewById(R.id.cartEmptyText)
        itemCount = findViewById(R.id.cartItemCount)
        subtotalText = findViewById(R.id.cartSubtotal)
        summary = findViewById(R.id.cartSummary)
        checkoutButton = findViewById(R.id.cartCheckoutButton)

        findViewById<TextView>(R.id.cartBackButton)
            .setOnClickListener {
                finish()
            }

        checkoutButton.setOnClickListener {
            if (entries.isNotEmpty()) {
                val intent = Intent(
                    this,
                    CheckoutActivity::class.java
                )
                startActivity(intent)
            }
        }
    }

    // Reload the bag when the user returns to this screen.
    override fun onResume() {
        super.onResume()
        loadCart()
    }

    // Convert density-independent spacing to pixels for views built in code.
    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private var entries = emptyList<MarketplaceAccount.CartEntry>()

    // Load the signed-in user's cart and show an error if the request fails.
    private fun loadCart() {
        MarketplaceAccount.loadCart().addOnCompleteListener(this) { task ->
            if (task.isSuccessful) {
                entries = task.result
                displayCart()
            } else {
                Toast.makeText(this, "Could not load your bag.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Wait for a cart change to finish, then reload the bag.
    private fun updateCart(task: Task<Void>) {
        task.addOnCompleteListener(this) { result ->
            if (!result.isSuccessful) Toast.makeText(this, "Could not update your bag.", Toast.LENGTH_SHORT).show()
            loadCart()
        }
    }

    // Rebuild the item rows and subtotal from the current cart entries.
    private fun displayCart() {
        itemsContainer.removeAllViews()

        val isEmpty = entries.isEmpty()

        emptyText.visibility =
            if (isEmpty) View.VISIBLE else View.GONE

        summary.visibility =
            if (isEmpty) View.GONE else View.VISIBLE

        itemCount.text =
            "${entries.sumOf { it.quantity }} item(s)"

        subtotalText.text =
            "$%.2f CAD".format(entries.sumOf { it.item.price * it.quantity })

        entries.forEach { entry ->
            val item = entry.item

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(14), dp(14), dp(14))
                setBackgroundColor(Color.WHITE)

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(12)
                }
            }

            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val image = ImageView(this).apply {
                showListingPhoto(item.image, item.imageResId)
                scaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = LinearLayout.LayoutParams(
                    dp(92),
                    dp(108)
                )
            }

            val details = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), 0, 0, 0)

                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            val nameText = TextView(this).apply {
                text = item.name
                textSize = 17f
                setTextColor(Color.parseColor("#29251F"))
                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )
            }

            val sizeText = TextView(this).apply {
                text = "Size: ${item.size}"
                textSize = 13f
                setTextColor(Color.parseColor("#655C4F"))
            }

            val priceText = TextView(this).apply {
                text = "$%.2f CAD".format(item.price)
                textSize = 16f
                setTextColor(Color.parseColor("#9C7B3E"))
                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )
            }

            details.addView(nameText)
            details.addView(sizeText)
            details.addView(priceText)

            topRow.addView(image)
            topRow.addView(details)

            val controls = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(12), 0, 0)
            }

            val minusButton = Button(this).apply {
                text = "−"
                textSize = 18f
                isAllCaps = false
                setOnClickListener {
                    updateCart(MarketplaceAccount.changeQuantity(item.id, -1))
                }
            }

            val quantityText = TextView(this).apply {
                text = entry.quantity.toString()
                textSize = 16f
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#29251F"))
                minWidth = dp(36)
            }

            val plusButton = Button(this).apply {
                text = "+"
                textSize = 18f
                isAllCaps = false
                setOnClickListener {
                    updateCart(MarketplaceAccount.changeQuantity(item.id, 1))
                }
            }

            val removeButton = TextView(this).apply {
                text = "Remove"
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(8), 0, dp(8))
                setTextColor(Color.parseColor("#9C7B3E"))
                setOnClickListener {
                    updateCart(MarketplaceAccount.removeFromCart(item.id))
                }
            }

            controls.addView(minusButton)
            controls.addView(quantityText)
            controls.addView(plusButton)

            val spacer = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    dp(1),
                    1f
                )
            }

            controls.addView(spacer)
            controls.addView(removeButton)

            card.addView(topRow)
            card.addView(controls)

            itemsContainer.addView(card)
        }
    }
}
