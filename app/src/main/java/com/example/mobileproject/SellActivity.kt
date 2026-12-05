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
    // The Android media picker returns a URI for the selected file.
    private val photoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            photoUri = uri
            showPhoto()
        }
    }

    // VIDEO: When you choose a video, Android gives RESTYLE a reference so it can open the clip and show a preview.
    private val videoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) selectVideo(uri)
    }

    // PHOTO CAPTURE: When the camera finishes, check the saved photo and show it on the form.
    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = finishCapture(saved) ?: return@registerForActivityResult
        photoUri = uri
        showPhoto()
    }

    // VIDEO CAPTURE: Ask the camera to record a clip and pass the result to selectVideo.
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

    // CAPTURE RESULT: Discard cancelled or empty captures and return the URI of a valid file.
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

    // CAMERA OUTPUT: Prepare a temporary file and give the camera a URI to save the capture.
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

    // VIDEO VALIDATION: Accept an MP4 up to 25 MB, then start its preview.
    private fun selectVideo(uri: Uri) {
        if (contentResolver.getType(uri) != "video/mp4" || (mediaSize(uri) ?: Long.MAX_VALUE) > maxVideoBytes) {
            Toast.makeText(this, "Choose an MP4 video up to 25 MB.", Toast.LENGTH_LONG).show()
            return
        }
        videoUri = uri
        showVideo(play = true)
    }

    // Ask Android for the size of the selected file.
    private fun mediaSize(uri: Uri): Long? = runCatching {
        contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use {
            if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null
        }
    }.getOrNull()

    // VIDEO PLAYBACK: Load the clip into VideoView. Play it or show the first frame.
    private fun showVideo(play: Boolean) {
        videoPreview.stopPlayback()
        val uri = videoUri
        videoPreview.visibility = if (uri == null) View.GONE else View.VISIBLE
        removeVideo.visibility = videoPreview.visibility
        chooseVideo.setText(if (uri == null) R.string.sell_choose_video else R.string.replace_listing_video)
        if (uri != null) {
            // AUDIO: When you play the preview, you hear the sound that comes with the video.
            videoPreview.setVideoURI(uri)
            if (play) videoPreview.start() else videoPreview.seekTo(1)
        }
    }

    // LIFECYCLE: Pause the preview when Sell leaves the foreground.
    override fun onPause() {
        videoPreview.pause()
        super.onPause()
    }

    // LIFECYCLE: Stop playback and release the video player when Sell closes.
    override fun onDestroy() {
        videoPreview.stopPlayback()
        super.onDestroy()
    }

    // PHOTO PREVIEW: Show the selected photo and update the photo buttons.
    private fun showPhoto() {
        preview.setImageURI(photoUri)
        preview.visibility = if (photoUri == null) View.GONE else View.VISIBLE
        removePhoto.visibility = preview.visibility
        choosePhoto.setText(if (photoUri == null) R.string.sell_choose_photo else R.string.replace_listing_photo)
    }

    // SCREEN STATE: Keep the media references if Android recreates the screen.
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("pendingCapture", pendingCapture?.toString())
        outState.putString("videoUri", videoUri?.toString())
        outState.putString("photoUri", photoUri?.toString())
        super.onSaveInstanceState(outState)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // UI: This opens the Sell screen, where you enter the item details and add photos or videos.
        setContentView(R.layout.activity_sell)
        pendingCapture = savedInstanceState?.getString("pendingCapture")?.let(Uri::parse)


        val takePhotoButton = findViewById<Button>(R.id.sellTakePhoto)
        val recordVideoButton = findViewById<Button>(R.id.sellRecordVideo)
        // CAMERA / SENSORS: Take Photo opens the camera. The image sensor captures a still photo.
        takePhotoButton.setOnClickListener { launchCapture(".jpg", takePhoto) }

        // VIDEO / SENSORS: Record Video uses the same image sensor. The microphone captures sound.
        recordVideoButton.setOnClickListener { launchCapture(".mp4", recordVideo) }
        choosePhoto = findViewById(R.id.sellChoosePhoto)
        chooseVideo = findViewById(R.id.sellChooseVideo)
        removePhoto = findViewById(R.id.sellRemovePhoto)

        // REMOVE PHOTO: Clear the selected photo and refresh the preview.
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

        // CHOOSE VIDEO: Open the Android picker to select a clip that already exists.
        chooseVideo.setOnClickListener {
            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
        }

        // REMOVE VIDEO: Clear the selected clip and hide the player.
        removeVideo.setOnClickListener {
            videoUri = null
            showVideo(play = false)
        }

        // CHOOSE PHOTO: Open the Android picker for images.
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

        val citySpinner = findViewById<Spinner>(R.id.sellCity)

        // Fill a drop-down with the choices available for that field.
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

        setupSpinner(
            citySpinner,
            listOf(
                "Select a city",
                "Oshawa",
                "Whitby",
                "Ajax",
                "Pickering",
                "Toronto"
            )
        )

        findViewById<TextView>(R.id.sellBackButton)
            .setOnClickListener {
                finish()
            }

        val sellerNameInput = findViewById<EditText>(R.id.sellSellerName)
        sellerNameInput.setText(FirebaseAuth.getInstance().currentUser?.displayName.orEmpty())

        val publishButton = findViewById<Button>(R.id.publishItemButton)
        // PUBLISH ITEM: Read the form, validate it, and send the listing for saving.
        publishButton.setOnClickListener {

            val name = nameInput.text.toString().trim()
            val priceText = priceInput.text.toString().trim()
            val size = sizeInput.text.toString().trim()
            val description =
                descriptionInput.text.toString().trim()

            // Validate the listing before starting file operations or a Firestore write.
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

            // AUTHENTICATION: Require a signed-in account and use its UID as the seller ID.
            val user = FirebaseAuth.getInstance().currentUser
            if (user == null) {
                Toast.makeText(this, "Sign in to publish an item", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val sellerName = sellerNameInput.text.toString().trim()
            if (sellerName.isBlank()) {
                sellerNameInput.error = "Enter the seller name to show on this listing."
                sellerNameInput.requestFocus()
                return@setOnClickListener
            }

            // CITY: Use the city selected on the form as the listing location.
            val city = citySpinner.selectedItem.toString()

            if (city == "Select a city") {
                Toast.makeText(this, "Please select a city", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val category = categorySpinner.selectedItem.toString()
            val condition = conditionSpinner.selectedItem.toString()
            val style = styleSpinner.selectedItem.toString()
            val video = videoUri
            val photo = photoUri
            // Prevent a second submission while the current publication is in progress.
            publishButton.isEnabled = false
            choosePhoto.isEnabled = false
            chooseVideo.isEnabled = false
            takePhotoButton.isEnabled = false
            recordVideoButton.isEnabled = false
            removePhoto.isEnabled = false
            removeVideo.isEnabled = false
            val publishLabel = publishButton.text
            publishButton.text = if (video == null) "Publishing..." else "Saving video and publishing..."

            // SUBMISSION RESULT: Re-enable the controls when the save finishes or fails.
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
                
                // DATABASE: Pass the listing details and media to MarketplaceListings.publish.
                // That function saves the listing and photo in Firestore and any video locally.
                MarketplaceListings.publish(
                    context = this,
                    name = name,
                    price = price,
                    size = size,
                    category = category,
                    condition = condition,
                    style = style,
                    description = description,
                    sellerUid = user.uid,
                    sellerName = sellerName,
                    image = image,
                    video = video,
                    city = city
                ).addOnCompleteListener(this) { task ->
                    restoreButtons()
                    if (task.isSuccessful) {
                        Toast.makeText(this, "$name published successfully!", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        val message = if (video == null) {
                            "Could not publish. Check your connection and try again."
                        } else {
                            "Could not save the video or publish. Check device space and your connection."
                        }

                        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                    }
                }
            }

            if (photo == null) {
                publish("")
            } else {
                // Encode the photo off the UI thread, then return to the UI thread to continue publishing.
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
