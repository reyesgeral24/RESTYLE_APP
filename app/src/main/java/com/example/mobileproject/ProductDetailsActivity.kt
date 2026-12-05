
package com.example.mobileproject

import android.content.Intent
import android.widget.ImageButton
import android.os.Bundle
import android.net.Uri
import android.widget.VideoView
import android.view.View
import android.view.MotionEvent
import android.view.ViewConfiguration
import com.google.firebase.storage.FirebaseStorage
import kotlin.math.abs
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class ProductDetailsActivity : AppCompatActivity() {

    private var productVideo: VideoView? = null
    private var videoRequested = false
    private var videoEnded = false

    private lateinit var product: ClothingItem
    private lateinit var favoriteButton: ImageButton

    // Read the selected item's details and connect its buttons.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_details)

        val productId = intent.getStringExtra("id")
        if (productId.isNullOrBlank()) {
            finish()
            return
        }

        product = ClothingItem(
            id = productId,
            sellerUid = intent.getStringExtra("sellerUid"),
            image = intent.getStringExtra("image"),
            videoPath = intent.getStringExtra("videoPath"),
            name = intent.getStringExtra("name") ?: "Product",
            price = intent.getDoubleExtra("price", 0.0),
            size = intent.getStringExtra("size") ?: "N/A",
            category = intent.getStringExtra("category") ?: "N/A",
            color = intent.getStringExtra("color") ?: "",
            style = intent.getStringExtra("style") ?: "",
            condition = intent.getStringExtra("condition") ?: "N/A",
            description = intent.getStringExtra("description") ?: "",
            seller = intent.getStringExtra("seller") ?: "Unknown Seller",
            imageResId = intent.getIntExtra(
                "imageResId",
                R.drawable.ic_launcher_foreground
            )
        )

        favoriteButton =
            findViewById(R.id.favoriteButton)

        findViewById<ImageView>(R.id.detailImage)
            .showListingPhoto(product.image, product.imageResId)

        val demoVideo = product.id == "demo-beige-heels"
        val videoPath = product.videoPath
        val signedInUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        val localVideo = if (signedInUid != null && signedInUid == product.sellerUid) {
            LocalListingVideos(applicationContext).use { it.find(product.id, signedInUid) }
        } else {
            null
        }
        if (localVideo != null || demoVideo || videoPath == "listing-videos/${product.sellerUid}/${product.id}") {
            setupProductVideo(videoPath, localVideo)
        }

        findViewById<TextView>(R.id.detailName).text =
            product.name

        findViewById<TextView>(R.id.detailPrice).text =
            "$%.2f CAD".format(product.price)

        findViewById<TextView>(R.id.detailInfo).text =
            "Size: ${product.size}  •  " +
                    "${product.category}  •  ${product.condition}"

        findViewById<TextView>(R.id.detailDescription).text =
            product.description

        findViewById<TextView>(R.id.detailSeller).text =
            "Seller: ${product.seller}"

        findViewById<TextView>(R.id.backButton)
            .setOnClickListener {
                finish()
            }

        favoriteButton.isEnabled = false
        favoriteButton.setOnClickListener {
            favoriteButton.isEnabled = false
            val save = !isFavorite
            MarketplaceAccount.setFavorite(this, product.id, save).addOnCompleteListener(this) { task ->
                if (!task.isSuccessful) {
                    Toast.makeText(this, "Could not update saved items.", Toast.LENGTH_SHORT).show()
                }
                refreshFavorite()
            }
        }

        findViewById<TextView>(R.id.contactSellerButton)
            .setOnClickListener {
                val chatIntent = Intent(
                    this,
                    ContactSellerActivity::class.java
                )

                chatIntent.putExtra("listingId", product.id)
                chatIntent.putExtra("sellerUid", product.sellerUid)
                chatIntent.putExtra("image", product.image)
                chatIntent.putExtra("seller", product.seller)
                chatIntent.putExtra("name", product.name)
                chatIntent.putExtra("price", product.price)
                chatIntent.putExtra(
                    "imageResId",
                    product.imageResId
                )

                startActivity(chatIntent)
            }

        findViewById<View>(R.id.styleButton)
            .setOnClickListener {
                val styleIntent = Intent(
                    this,
                    StyleRecommendationsActivity::class.java
                )

                styleIntent.putExtra("id", product.id)
                styleIntent.putExtra("name", product.name)
                styleIntent.putExtra("category", product.category)
                styleIntent.putExtra("style", product.style)
                styleIntent.putExtra("color", product.color)

                startActivity(styleIntent)
            }

        val addToCart = findViewById<Button>(R.id.addToCartButton)
        addToCart.setOnClickListener {
            addToCart.isEnabled = false
            MarketplaceAccount.changeQuantity(product.id, 1).addOnCompleteListener(this) { task ->
                addToCart.isEnabled = true
                val message = if (task.isSuccessful) "Added to your bag" else "Could not update your bag"
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.buyNowButton)
            .setOnClickListener {
                val checkoutIntent = Intent(
                    this,
                    CheckoutActivity::class.java
                )

                checkoutIntent.putExtra(
                    "directPurchase",
                    true
                )

                checkoutIntent.putExtra("id", product.id)
                checkoutIntent.putExtra("sellerUid", product.sellerUid)
                checkoutIntent.putExtra("image", product.image)
                checkoutIntent.putExtra("name", product.name)
                checkoutIntent.putExtra("price", product.price)
                checkoutIntent.putExtra("size", product.size)
                checkoutIntent.putExtra("category", product.category)
                checkoutIntent.putExtra("color", product.color)
                checkoutIntent.putExtra("style", product.style)
                checkoutIntent.putExtra("condition", product.condition)
                checkoutIntent.putExtra(
                    "description",
                    product.description
                )
                checkoutIntent.putExtra("seller", product.seller)
                checkoutIntent.putExtra(
                    "imageResId",
                    product.imageResId
                )

                startActivity(checkoutIntent)
            }
    }

    // Refresh whether the item is saved when the user returns.
    override fun onResume() {
        super.onResume()

        if (::favoriteButton.isInitialized) {
            if (::product.isInitialized) refreshFavorite()
        }
    }

    private var isFavorite = false

    // Check whether the current user has saved this listing.
    private fun refreshFavorite() {
        MarketplaceAccount.isFavorite(this, product.id).addOnCompleteListener(this) { task ->
            favoriteButton.isEnabled = task.isSuccessful
            if (task.isSuccessful) {
                isFavorite = task.result
                updateFavoriteButton()
            }
        }
    }

    // Show the heart state for this listing.
    private fun updateFavoriteButton() {
        favoriteButton.setImageResource(
            if (isFavorite) R.drawable.ic_nf_heart_filled else R.drawable.ic_nf_heart
        )
        favoriteButton.contentDescription = getString(
            if (isFavorite) R.string.remove_from_favorites else R.string.add_to_favorites
        )
    }

    // Let the user switch between the photo and video and play the clip with its sound.
    private fun setupProductVideo(videoPath: String?, localVideo: Uri?) {
        val image = findViewById<ImageView>(R.id.detailImage)
        val video = findViewById<VideoView>(R.id.detailVideo)
        val button = findViewById<Button>(R.id.detailVideoButton)
        productVideo = video
        val page = findViewById<Button>(R.id.detailMediaPage)
        val hasPhoto = product.id == "demo-beige-heels" || !product.image.isNullOrBlank()
        var showingVideo = false
        var videoRequest = 0

        // Pause the video and switch back to the listing photo.
        fun showPhoto() {
            videoRequest++
            showingVideo = false
            video.pause()
            video.visibility = View.GONE
            image.visibility = View.VISIBLE
            button.visibility = View.GONE
            button.isEnabled = true
            if (!videoRequested) button.setText(R.string.play_product_video)
            page.text = "Video  ›"
        }

        // Show the video player and its controls.
        fun showVideo() {
            showingVideo = true
            image.visibility = View.GONE
            video.visibility = View.VISIBLE
            button.visibility = View.VISIBLE
            if (videoRequested && !videoEnded) button.setText(R.string.resume_product_video)
            page.text = "‹  Photo"
        }

        if (hasPhoto) {
            page.visibility = View.VISIBLE
            showPhoto()
            page.setOnClickListener { if (showingVideo) showPhoto() else showVideo() }
            val threshold = ViewConfiguration.get(this).scaledTouchSlop * 4
            var startX = 0f
            var startY = 0f
            val swipe = View.OnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = event.x
                        startY = event.y
                    }
                    MotionEvent.ACTION_UP -> {
                        val dx = event.x - startX
                        if (abs(dx) > threshold && abs(dx) > abs(event.y - startY)) {
                            if (dx < 0 && !showingVideo) showVideo()
                            if (dx > 0 && showingVideo) showPhoto()
                        }
                    }
                }
                true
            }
            image.setOnTouchListener(swipe)
            video.setOnTouchListener(swipe)
        } else {
            showVideo()
        }

        // VideoView renders the clip using Android's MediaPlayer.
        video.setOnPreparedListener { player ->
            player.isLooping = false
        }
        video.setOnCompletionListener {
            videoEnded = true
            button.setText(R.string.replay_product_video)
        }
        video.setOnErrorListener { _, _, _ ->
            video.stopPlayback()
            videoRequested = false
            videoEnded = false
            video.visibility = View.GONE
            image.visibility = View.VISIBLE
            button.setText(R.string.play_product_video)
            Toast.makeText(this, R.string.product_video_error, Toast.LENGTH_SHORT).show()
            true
        }

        button.setOnClickListener {
            when {
                !videoRequested -> {
                    // Open the video from the given URI and start playback.
                    fun startVideo(uri: Uri) {
                        videoRequested = true
                        video.setVideoURI(uri)
                        video.start()
                        button.setText(R.string.pause_product_video)
                    }

                    if (localVideo != null) {
                        startVideo(localVideo)
                    } else if (videoPath == null) {
                        startVideo(Uri.parse("android.resource://$packageName/${R.raw.demo_sandals_style}"))
                    } else {
                        val request = ++videoRequest
                        button.isEnabled = false
                        FirebaseStorage.getInstance().reference.child(videoPath).downloadUrl
                            .addOnCompleteListener(this) { task ->
                                if (request != videoRequest) return@addOnCompleteListener
                                button.isEnabled = true
                                if (task.isSuccessful) {
                                    startVideo(task.result)
                                } else {
                                    Toast.makeText(this, R.string.product_video_error, Toast.LENGTH_SHORT).show()
                                }
                            }
                    }
                }
                video.isPlaying -> {
                    video.pause()
                    button.setText(R.string.resume_product_video)
                }
                else -> {
                    if (videoEnded) video.seekTo(0)
                    videoEnded = false
                    video.start()
                    button.setText(R.string.pause_product_video)
                }
            }
        }
    }

    // Pause the clip when the user leaves the screen.
    override fun onPause() {
        val video = productVideo
        if (videoRequested && !videoEnded && video != null) {
            video.pause()
            findViewById<Button>(R.id.detailVideoButton).setText(R.string.resume_product_video)
        }
        super.onPause()
    }

    // Stop playback and release the video player.
    override fun onDestroy() {
        productVideo?.stopPlayback()
        super.onDestroy()
    }
}
