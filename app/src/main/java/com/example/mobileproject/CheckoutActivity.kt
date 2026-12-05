
package com.example.mobileproject

import android.graphics.Color
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class CheckoutActivity : AppCompatActivity() {

    private lateinit var itemsContainer: LinearLayout
    private lateinit var subtotalText: TextView
    private lateinit var emptyText: TextView
    private lateinit var summarySection: LinearLayout
    private lateinit var confirmButton: Button

    private lateinit var buyerNameInput: EditText
    private lateinit var buyerEmailInput: EditText

    private var isDirectPurchase = false
    private var checkoutEntries =
        emptyList<MarketplaceAccount.CartEntry>()

    // Set up checkout and load the items for Buy Now or the shopping bag.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_checkout)

        itemsContainer =
            findViewById(R.id.checkoutItemsContainer)

        subtotalText =
            findViewById(R.id.checkoutSubtotal)

        emptyText =
            findViewById(R.id.checkoutEmptyText)

        summarySection =
            findViewById(R.id.checkoutSummarySection)

        confirmButton =
            findViewById(R.id.checkoutConfirmButton)

        buyerNameInput =
            findViewById(R.id.checkoutBuyerName)

        buyerEmailInput =
            findViewById(R.id.checkoutBuyerEmail)

        findViewById<TextView>(R.id.checkoutBackButton)
            .setOnClickListener {
                finish()
            }

        isDirectPurchase =
            intent.getBooleanExtra("directPurchase", false)

        if (isDirectPurchase) {
            val productId = intent.getStringExtra("id")
            if (productId.isNullOrBlank()) {
                finish()
                return
            }

            val item = ClothingItem(
                id = productId,
                sellerUid = intent.getStringExtra("sellerUid"),
                image = intent.getStringExtra("image"),
                name = intent.getStringExtra("name") ?: "Product",
                price = intent.getDoubleExtra("price", 0.0),
                size = intent.getStringExtra("size") ?: "N/A",
                category = intent.getStringExtra("category") ?: "N/A",
                color = intent.getStringExtra("color") ?: "",
                style = intent.getStringExtra("style") ?: "",
                condition = intent.getStringExtra("condition") ?: "",
                description = intent.getStringExtra("description") ?: "",
                seller = intent.getStringExtra("seller") ?: "Seller",
                imageResId = intent.getIntExtra(
                    "imageResId",
                    R.drawable.ic_launcher_foreground
                )
            )

            checkoutEntries = listOf(
                MarketplaceAccount.CartEntry(item, 1)
            )
        } else {
            MarketplaceAccount.loadCart().addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    checkoutEntries = task.result
                    displayOrder()
                } else {
                    Toast.makeText(this, "Could not load checkout items.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        displayOrder()

        confirmButton.setOnClickListener {
            confirmRequest()
        }
    }

    // Convert density-independent spacing to pixels for the order summary.
    private fun dp(value: Int): Int {
        return (
                value * resources.displayMetrics.density
                ).toInt()
    }

    // Show the selected items, their quantities, and the order subtotal.
    private fun displayOrder() {
        itemsContainer.removeAllViews()

        val hasItems = checkoutEntries.isNotEmpty()

        emptyText.visibility =
            if (hasItems) View.GONE else View.VISIBLE

        summarySection.visibility =
            if (hasItems) View.VISIBLE else View.GONE

        confirmButton.isEnabled = hasItems

        val subtotal = checkoutEntries.sumOf {
            it.item.price * it.quantity
        }

        subtotalText.text =
            "$%.2f CAD".format(subtotal)

        checkoutEntries.forEach { entry ->

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(
                    dp(12),
                    dp(12),
                    dp(12),
                    dp(12)
                )
                setBackgroundColor(Color.WHITE)

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(10)
                }
            }

            val image = ImageView(this).apply {
                showListingPhoto(entry.item.image, entry.item.imageResId)
                scaleType = ImageView.ScaleType.CENTER_CROP

                layoutParams = LinearLayout.LayoutParams(
                    dp(82),
                    dp(92)
                )
            }

            val details = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(6), 0, 0)
            }

            val name = TextView(this).apply {
                text = entry.item.name
                textSize = 16f
                setTextColor(Color.parseColor("#29251F"))
                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )
            }

            val quantity = TextView(this).apply {
                text = "Quantity: ${entry.quantity}"
                textSize = 13f
                setTextColor(Color.parseColor("#655C4F"))
            }

            val price = TextView(this).apply {
                text = "$%.2f CAD".format(
                    entry.item.price * entry.quantity
                )
                textSize = 16f
                setTextColor(Color.parseColor("#9C7B3E"))
            }

            details.addView(name)
            details.addView(quantity)
            details.addView(price)

            row.addView(image)
            row.addView(details)

            itemsContainer.addView(row)
        }
    }

    // Validate contact details, then save a purchase request without processing payment.
    private fun confirmRequest() {

        if (checkoutEntries.isEmpty()) {
            return
        }

        val buyerName =
            buyerNameInput.text.toString().trim()

        val buyerEmail =
            buyerEmailInput.text.toString().trim()

        if (buyerName.isEmpty()) {
            buyerNameInput.error =
                "Please enter your name"
            buyerNameInput.requestFocus()
            return
        }

        if (
            buyerEmail.isEmpty() ||
            !Patterns.EMAIL_ADDRESS.matcher(buyerEmail).matches()
        ) {
            buyerEmailInput.error =
                "Please enter a valid email"
            buyerEmailInput.requestFocus()
            return
        }

        confirmButton.isEnabled = false
        MarketplaceAccount.requestPurchase(checkoutEntries, buyerName, buyerEmail, !isDirectPurchase)
            .addOnCompleteListener(this) { task ->
                if (!task.isSuccessful) {
                    confirmButton.isEnabled = true
                    Toast.makeText(this, "Could not save the request. Review your bag and try again.", Toast.LENGTH_LONG).show()
                    return@addOnCompleteListener
                }

                AlertDialog.Builder(this)
                    .setTitle("Purchase request sent")
                    .setMessage("Your request is pending. No payment was processed.")
                    .setPositiveButton("Done") { _, _ -> finish() }
                    .setCancelable(false)
                    .show()
            }
    }
}
