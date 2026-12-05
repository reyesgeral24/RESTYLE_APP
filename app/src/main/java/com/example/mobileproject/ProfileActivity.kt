
package com.example.mobileproject

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

import android.content.DialogInterface
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.text.InputType
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class ProfileActivity : AppCompatActivity() {

    private var myListings: List<ClothingItem>? = null
    private lateinit var listingCount: TextView
    private lateinit var savedCount: TextView

    // Set up the account screen and connect its buttons.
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

                val dialog = profileDialog("My Listings")
                if (listings.isEmpty()) {
                    dialog.setMessage("You haven't published any items yet.")
                } else {
                    val rows = listings.map { "${it.name} — $%.2f CAD".format(it.price) }.toTypedArray()
                    dialog.setItems(rows) { _, index -> manageListing(listings[index]) }
                }
                dialog
                    .setPositiveButton("OK", null)
                    .setNeutralButton("Sell an Item") { _, _ ->
                        startActivity(
                            Intent(this, SellActivity::class.java)
                        )
                    }
                val importCount = MarketplaceListings.importListingCount(this)
                if (importCount > 0) {
                    dialog.setNegativeButton("Import $importCount listings") { _, _ ->
                        MarketplaceListings.importListings(this).addOnCompleteListener(this) { task ->
                            val notice = if (task.isSuccessful) {
                                "Imported ${task.result} listings."
                            } else {
                                task.exception?.message ?: "Could not import listings."
                            }
                            Toast.makeText(this, notice, Toast.LENGTH_LONG).show()
                            if (task.isSuccessful) recreate()
                        }
                    }
                }
                showProfileDialog(dialog)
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

        findViewById<TextView>(R.id.profileSignOut).setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
        }

        findViewById<TextView>(R.id.profileAbout)
            .setOnClickListener {
                showProfileDialog(
                    profileDialog("About RESTYLE")
                        .setMessage(
                            "RESTYLE is a secondhand fashion marketplace " +
                                "designed to help people discover, sell, and " +
                                "give pre-loved clothing a new life.\n\n" +
                                getString(R.string.brand_tagline)
                        )
                        .setPositiveButton("Close", null)
                )
            }
    }

    // Offer Edit and Remove for the selected listing.
    private fun manageListing(item: ClothingItem) {
        showProfileDialog(
            profileDialog(item.name)
                .setPositiveButton("Edit") { _, _ -> editListing(item) }
                .setNegativeButton("Remove") { _, _ ->
                    showProfileDialog(
                        profileDialog("Remove listing?")
                            .setMessage("This will remove ${item.name} from Marketplace.")
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Remove") { _, _ ->
                                finishListingChange(MarketplaceListings.removeListing(item.id), "Listing removed.")
                            }
                    )
                }
                .setNeutralButton("Back", null)
        )
    }

    // Show the edit form, check the changes, and save them in Firestore.
    private fun editListing(item: ClothingItem) {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), 0, dp(24), 0)
        }
        fun field(label: String, value: String, type: Int): EditText {
            val caption = TextView(this).apply {
                text = label
                setTextColor(Color.parseColor("#29251F"))
            }
            val input = EditText(this).apply {
                id = android.view.View.generateViewId()
                inputType = type
                setTextColor(Color.parseColor("#29251F"))
                setText(value)
            }
            caption.labelFor = input.id
            form.addView(caption)
            form.addView(input)
            return input
        }
        val name = field("Item name", item.name, InputType.TYPE_CLASS_TEXT)
        val price = field("Price in CAD", item.price.toString(), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val description = field("Description", item.description, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        val scroll = android.widget.ScrollView(this).apply { addView(form) }
        val dialog = showProfileDialog(
            profileDialog("Edit listing").setView(scroll)
                .setNegativeButton("Cancel", null).setPositiveButton("Save", null)
        )
        val save = dialog.getButton(DialogInterface.BUTTON_POSITIVE)
        save.setOnClickListener {
            val title = name.text.toString().trim()
            val amount = price.text.toString().toDoubleOrNull()
            val details = description.text.toString().trim()
            if (title.isEmpty() || title.length > 200) {
                name.error = "Enter a name up to 200 characters"
            } else if (amount == null || !amount.isFinite() || amount <= 0 || amount > 1_000_000) {
                price.error = "Enter a valid price"
            } else if (details.length > 5000) {
                description.error = "Use up to 5000 characters"
            } else {
                dialog.dismiss()
                finishListingChange(MarketplaceListings.editListing(item.id, title, amount, details), "Listing updated.")
            }
        }
    }

    // Show the result and refresh the profile after a successful change.
    private fun finishListingChange(task: com.google.android.gms.tasks.Task<Void>, success: String) {
        task.addOnCompleteListener(this) { result ->
            Toast.makeText(this, if (result.isSuccessful) success else "Could not update the listing.", Toast.LENGTH_LONG).show()
            if (result.isSuccessful) recreate()
        }
    }

    // Create a dialog using the profile screen's style.
    private fun profileDialog(title: String): AlertDialog.Builder {
        val heading = TextView(this).apply {
            text = title
            textSize = 24f
            typeface = Typeface.SERIF
            setTextColor(Color.parseColor("#29251F"))
            setPadding(dp(24), dp(20), dp(24), dp(8))
            androidx.core.view.ViewCompat.setAccessibilityHeading(this, true)
        }
        return AlertDialog.Builder(this).setCustomTitle(heading)
    }

    // Show the dialog and style its buttons.
    private fun showProfileDialog(builder: AlertDialog.Builder): AlertDialog {
        val dialog = builder.show()
        val background = GradientDrawable().apply {
            setColor(Color.parseColor("#F8F5EF"))
            cornerRadius = dp(16).toFloat()
        }
        dialog.window?.setBackgroundDrawable(InsetDrawable(background, dp(16), dp(12), dp(16), dp(12)))
        dialog.findViewById<TextView>(android.R.id.message)?.setTextColor(Color.parseColor("#29251F"))
        listOf(DialogInterface.BUTTON_POSITIVE, DialogInterface.BUTTON_NEGATIVE, DialogInterface.BUTTON_NEUTRAL)
            .forEach { button -> dialog.getButton(button).setTextColor(Color.parseColor("#785B2D")) }
        return dialog
    }

    // Convert Android spacing units into pixels.
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    // Load the conversations for the signed-in account.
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

    // Refresh the account details and counts when the user returns.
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
