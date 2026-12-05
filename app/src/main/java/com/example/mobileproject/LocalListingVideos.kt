package com.example.mobileproject

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import java.io.File

internal class LocalListingVideos(private val context: Context) :
    SQLiteOpenHelper(context, "listing_videos.db", null, 1) {

    // SQLite stores the listing ID, owner UID and filename used to look up each private video file.
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE videos (listing_id TEXT PRIMARY KEY, owner_uid TEXT NOT NULL, file_name TEXT NOT NULL)"
        )
    }

    // Schema version 1 has no migration yet.
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    // Copy the full clip, including audio, to private app storage and record its filename in SQLite.
    fun save(listingId: String, ownerUid: String, source: Uri) {
        val directory = File(context.filesDir, "listing-videos")
        check(directory.isDirectory || directory.mkdirs()) { "Could not create video directory" }
        val file = File(directory, "$listingId.mp4")
        try {
            val input = context.contentResolver.openInputStream(source)
                ?: error("Could not open selected video")
            input.use { stream ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var total = 0L
                    while (true) {
                        val read = stream.read(buffer)
                        if (read == -1) break
                        total += read
                        check(total <= 25L * 1024 * 1024) { "Video exceeds the size limit" }
                        output.write(buffer, 0, read)
                    }
                    check(total > 0) { "Video is empty" }
                }
            }
            writableDatabase.insertOrThrow("videos", null, ContentValues().apply {
                put("listing_id", listingId)
                put("owner_uid", ownerUid)
                put("file_name", file.name)
            })
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }

    // Look up the clip by listing ID and owner UID and return its URI if the file still exists.
    fun find(listingId: String, ownerUid: String): Uri? {
        return readableDatabase.query(
            "videos", arrayOf("file_name"), "listing_id = ? AND owner_uid = ?",
            arrayOf(listingId, ownerUid), null, null, null
        ).use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val file = File(File(context.filesDir, "listing-videos"), cursor.getString(0))
            file.takeIf { it.isFile }?.let(Uri::fromFile)
        }
    }

    // Remove the SQLite reference and delete the corresponding local video file.
    fun remove(listingId: String) {
        writableDatabase.delete("videos", "listing_id = ?", arrayOf(listingId))
        File(File(context.filesDir, "listing-videos"), "$listingId.mp4").delete()
    }
}
