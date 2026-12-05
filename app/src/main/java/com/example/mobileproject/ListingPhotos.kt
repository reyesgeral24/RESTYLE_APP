package com.example.mobileproject

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import java.io.ByteArrayOutputStream
import android.widget.ImageView
import com.google.firebase.storage.FirebaseStorage
import java.util.concurrent.Executors

internal val photoWorker = Executors.newSingleThreadExecutor()
private val listingImagePattern = Regex("listing-images/[^/]+/[^/]+")

// Display a listing photo and use the fallback image when needed.
internal fun ImageView.showListingPhoto(path: String?, fallback: Int) {
    val request = Any()
    tag = request
    setImageResource(fallback)
    if (path == null) return
    if (path.startsWith(inlinePhotoPrefix)) {
        photoWorker.execute {
            val data = path.removePrefix(inlinePhotoPrefix)
            if (data.length > maxEncodedPhotoLength) return@execute
            val bytes = runCatching { Base64.decode(data, Base64.NO_WRAP) }.getOrNull()
                ?: return@execute
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            post { if (tag === request && bitmap != null) setImageBitmap(bitmap) }
        }
        return
    }
    if (!listingImagePattern.matches(path)) return

    FirebaseStorage.getInstance().reference.child(path).getBytes(8L * 1024 * 1024)
        .addOnSuccessListener(photoWorker) { bytes ->
            val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, size)
            var sample = 1
            while (maxOf(size.outWidth, size.outHeight) / sample > 1200) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            post {
                // A recycled product card may now be displaying a different listing.
                if (tag === request && bitmap != null) setImageBitmap(bitmap)
            }
        }
}

private const val inlinePhotoPrefix = "data:image/jpeg;base64,"
private const val maxPhotoBytes = 96 * 1024
private const val maxEncodedPhotoLength = maxPhotoBytes * 4 / 3
private const val photoEdge = 640

// Resize and encode the selected photo before including it in the listing document.
internal fun encodeListingPhoto(resolver: ContentResolver, uri: Uri): String {
    val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val scale = (photoEdge.toFloat() / maxOf(info.size.width, info.size.height)).coerceAtMost(1f)
            decoder.setTargetSize(
                (info.size.width * scale).toInt().coerceAtLeast(1),
                (info.size.height * scale).toInt().coerceAtLeast(1)
            )
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > photoEdge) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: error("Cannot open selected photo")
    }

    return encodeListingBitmap(bitmap)
}

// Decode a catalog image at a reduced size before encoding it for import.
internal fun encodeBundledListingPhoto(resources: android.content.res.Resources, resourceId: Int): String {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(resources, resourceId, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > photoEdge) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val bitmap = BitmapFactory.decodeResource(resources, resourceId, options)
        ?: error("Cannot open bundled listing photo")
    return encodeListingBitmap(bitmap)
}

// Try lower JPEG quality until the photo fits the size limit, then encode it as Base64.
private fun encodeListingBitmap(bitmap: Bitmap): String {
    try {
        val output = ByteArrayOutputStream()
        for (quality in listOf(82, 65, 45, 25, 10)) {
            output.reset()
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output))
            if (output.size() <= maxPhotoBytes) {
                return inlinePhotoPrefix + Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
            }
        }
        error("Selected photo could not be compressed")
    } finally {
        bitmap.recycle()
    }
}