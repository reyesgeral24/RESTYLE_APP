
package com.example.mobileproject

import com.google.firebase.auth.FirebaseAuth

import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import androidx.activity.result.ActivityResultLauncher
import androidx.core.content.FileProvider
import java.io.File
import android.net.Uri
import android.view.View
import android.widget.ImageView
import android.provider.OpenableColumns
import android.widget.MediaController
import android.widget.VideoView
import com.google.firebase.storage.StorageException
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SellActivity : AppCompatActivity() {

    private var pendingCapture: Uri? = null
    private var videoUri: Uri? = null
    private lateinit var videoPreview: VideoView
    private lateinit var removeVideo: Button
    private lateinit var removePhoto: Button
    private lateinit var choosePhoto: Button
    private lateinit var chooseVideo: Button
    private var photoUri: Uri? = null
    private lateinit var preview: ImageView

    // The picker grants access only to the selected media item.
    private val photoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            photoUri = uri
            showPhoto()
        }
    }

    private val videoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) selectVideo(uri)
    }

    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = finishCapture(saved) ?: return@registerForActivityResult
        photoUri = uri
        showPhoto()
    }

    private val recordVideo = registerForActivityResult(
        object : ActivityResultContracts.CaptureVideo() {
            override fun createIntent(context: Context, input: Uri): Intent =
                super.createIntent(context, input)
                    .putExtra(MediaStore.EXTRA_SIZE_LIMIT, maxVideoBytes)
                    .putExtra(MediaStore.EXTRA_DURATION_LIMIT, 20)
        }
    ) { saved ->
        val uri = finishCapture(saved) ?: return@registerForActivityResult
        selectVideo(uri)
    }

    private fun finishCapture(saved: Boolean): Uri? {
        val uri = pendingCapture ?: return null
        pendingCapture = null
        if (!saved || (mediaSize(uri) ?: 0L) <= 0L) {
            contentResolver.delete(uri, null, null)
            if (saved) Toast.makeText(this, R.string.sell_capture_empty, Toast.LENGTH_LONG).show()
            return null
        }
        return uri
    }

    private fun launchCapture(suffix: String, launcher: ActivityResultLauncher<Uri>) {
        try {
            val folder = File(cacheDir, "sell-capture")
            if (!folder.isDirectory && !folder.mkdirs()) error("Could not create camera directory")
            val file = File.createTempFile("capture-", suffix, folder)
            val uri = FileProvider.getUriForFile(this, "$packageName.sell-media", file)
            pendingCapture = uri
            launcher.launch(uri)
        } catch (_: Exception) {
            finishCapture(saved = false)
            Toast.makeText(this, R.string.sell_capture_unavailable, Toast.LENGTH_LONG).show()
        }
    }

    private fun selectVideo(uri: Uri) {
        if (contentResolver.getType(uri) != "video/mp4" || (mediaSize(uri) ?: Long.MAX_VALUE) > maxVideoBytes) {
            Toast.makeText(this, "Choose an MP4 video up to 25 MB.", Toast.LENGTH_LONG).show()
            return
        }
        videoUri = uri
        showVideo(play = true)
    }

    private fun mediaSize(uri: Uri): Long? = runCatching {
        contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use {
            if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null
        }
    }.getOrNull()

    private fun showVideo(play: Boolean) {
        videoPreview.stopPlayback()
        val uri = videoUri
        videoPreview.visibility = if (uri == null) View.GONE else View.VISIBLE
        removeVideo.visibility = videoPreview.visibility
        chooseVideo.setText(if (uri == null) R.string.sell_choose_video else R.string.replace_listing_video)
        if (uri != null) {
            videoPreview.setVideoURI(uri)
            if (play) videoPreview.start() else videoPreview.seekTo(1)
        }
    }

    override fun onPause() {
        videoPreview.pause()
        super.onPause()
    }

    override fun onDestroy() {
        videoPreview.stopPlayback()
        super.onDestroy()
    }

    private fun showPhoto() {
        preview.setImageURI(photoUri)
        preview.visibility = if (photoUri == null) View.GONE else View.VISIBLE
        removePhoto.visibility = preview.visibility
        choosePhoto.setText(if (photoUri == null) R.string.sell_choose_photo else R.string.replace_listing_photo)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("pendingCapture", pendingCapture?.toString())
        outState.putString("videoUri", videoUri?.toString())
        outState.putString("photoUri", photoUri?.toString())
        super.onSaveInstanceState(outState)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sell)
        pendingCapture = savedInstanceState?.getString("pendingCapture")?.let(Uri::parse)
        val takePhotoButton = findViewById<Button>(R.id.sellTakePhoto)
        val recordVideoButton = findViewById<Button>(R.id.sellRecordVideo)
        takePhotoButton.setOnClickListener { launchCapture(".jpg", takePhoto) }
        recordVideoButton.setOnClickListener { launchCapture(".mp4", recordVideo) }
        choosePhoto = findViewById(R.id.sellChoosePhoto)
        chooseVideo = findViewById(R.id.sellChooseVideo)
        removePhoto = findViewById(R.id.sellRemovePhoto)
        removePhoto.setOnClickListener {
            photoUri = null
            showPhoto()
        }
        preview = findViewById(R.id.sellPhotoPreview)
        photoUri = savedInstanceState?.getString("photoUri")?.let(Uri::parse)
        showPhoto()
        videoPreview = findViewById(R.id.sellVideoPreview)
        removeVideo = findViewById(R.id.sellRemoveVideo)
        videoPreview.setMediaController(MediaController(this))
        videoPreview.setOnErrorListener { _, _, _ ->
            videoUri = null
            showVideo(play = false)
            Toast.makeText(this, "Could not play the selected video.", Toast.LENGTH_LONG).show()
            true
        }
        videoUri = savedInstanceState?.getString("videoUri")?.let(Uri::parse)
        showVideo(play = false)
        chooseVideo.setOnClickListener {
            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
        }
        removeVideo.setOnClickListener {
            videoUri = null
            showVideo(play = false)
        }
        choosePhoto.setOnClickListener {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        val nameInput =
            findViewById<EditText>(R.id.sellName)

        val priceInput =
            findViewById<EditText>(R.id.sellPrice)

        val sizeInput =
            findViewById<EditText>(R.id.sellSize)

        val descriptionInput =
            findViewById<EditText>(R.id.sellDescription)

        val categorySpinner =
            findViewById<Spinner>(R.id.sellCategory)

        val conditionSpinner =
            findViewById<Spinner>(R.id.sellCondition)

        val styleSpinner =
            findViewById<Spinner>(R.id.sellStyle)

        fun setupSpinner(
            spinner: Spinner,
            options: List<String>
        ) {
            val adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_item,
                options
            )

            adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )

            spinner.adapter = adapter
        }

        setupSpinner(
            categorySpinner,
            listOf(
                "Tops",
                "Bottoms",
                "Outerwear",
                "Accessories",
                "Dresses",
                "Shoes"
            )
        )

        setupSpinner(
            conditionSpinner,
            listOf(
                "New",
                "Like New",
                "Good",
                "Fair"
            )
        )

        setupSpinner(
            styleSpinner,
            listOf(
                "Casual",
                "Formal",
                "Streetwear",
                "Vintage"
            )
        )

        findViewById<TextView>(R.id.sellBackButton)
            .setOnClickListener {
                finish()
            }

        val publishButton = findViewById<Button>(R.id.publishItemButton)
        publishButton.setOnClickListener {

            val name = nameInput.text.toString().trim()
            val priceText = priceInput.text.toString().trim()
            val size = sizeInput.text.toString().trim()
            val description =
                descriptionInput.text.toString().trim()

            val price = priceText.toDoubleOrNull()

            if (
                name.isBlank() || name.length > 200 ||
                size.isBlank() ||
                description.isBlank() || description.length > 5000 ||
                price == null ||
                !price.isFinite() ||
                price <= 0.0 || price > 1000000.0
            ) {
                Toast.makeText(
                    this,
                    "Please enter valid item details and a price greater than zero.",
                    Toast.LENGTH_LONG
                ).show()

                return@setOnClickListener
            }

            val user = FirebaseAuth.getInstance().currentUser
            if (user == null) {
                Toast.makeText(this, "Sign in to publish an item", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val category = categorySpinner.selectedItem.toString()
            val condition = conditionSpinner.selectedItem.toString()
            val style = styleSpinner.selectedItem.toString()
            val video = videoUri
            val photo = photoUri
            publishButton.isEnabled = false
            choosePhoto.isEnabled = false
            chooseVideo.isEnabled = false
            takePhotoButton.isEnabled = false
            recordVideoButton.isEnabled = false
            removePhoto.isEnabled = false
            removeVideo.isEnabled = false
            val publishLabel = publishButton.text
            publishButton.text = if (video == null) "Publishing..." else "Uploading video..."
            fun restoreButtons() {
                publishButton.isEnabled = true
                choosePhoto.isEnabled = true
                chooseVideo.isEnabled = true
                takePhotoButton.isEnabled = true
                recordVideoButton.isEnabled = true
                removePhoto.isEnabled = true
                removeVideo.isEnabled = true
                publishButton.text = publishLabel
            }

            fun publish(image: String) {
                MarketplaceListings.publish(
                    name = name,
                    price = price,
                    size = size,
                    category = category,
                    condition = condition,
                    style = style,
                    description = description,
                    sellerUid = user.uid,
                    sellerName = user.displayName?.takeIf { it.isNotBlank() } ?: "RESTYLE seller",
                    image = image,
                    video = video
                ).addOnCompleteListener(this) { task ->
                    restoreButtons()
                    if (task.isSuccessful) {
                        Toast.makeText(this, "$name published successfully!", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        val message = if (task.exception is StorageException) {
                            "Could not upload the video. Check Firebase Storage access and try again."
                        } else {
                            "Could not publish. Check your connection and try again."
                        }
                        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                    }
                }
            }

            if (photo == null) {
                publish("")
            } else {
                photoWorker.execute {
                    val image = runCatching { encodeListingPhoto(contentResolver, photo) }.getOrNull()
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        if (image == null) {
                            restoreButtons()
                            Toast.makeText(this, "Could not prepare the photo. Choose another image.", Toast.LENGTH_LONG).show()
                        } else {
                            publish(image)
                        }
                    }
                }
            }
        }
    }
}
private const val maxVideoBytes = 25L * 1024 * 1024
