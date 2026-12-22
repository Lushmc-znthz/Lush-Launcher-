package com.example.domain

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Size
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedMediaInfo(
    val file: File,
    val name: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val durationMs: Long = 0L,
    val resolutionText: String = "",
    val mediaStoreUri: Uri? = null
)

/**
 * Automatically saves recorded MP4 videos to Movies/LUSH LAUNCHER and PNG screenshots to
 * Pictures/LUSH LAUNCHER using scoped MediaStore (zero broad storage permissions on Android 10+).
 */
object LushMediaStore {
    const val MOVIES_SUBFOLDER = "Movies/LUSH LAUNCHER"
    const val PICTURES_SUBFOLDER = "Pictures/LUSH LAUNCHER"

    fun saveVideoToGallery(context: Context, sourceFile: File): Uri? {
        if (!sourceFile.exists() || sourceFile.length() <= 0L) return null
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, sourceFile.name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.DATE_ADDED, System.currentTimeMillis() / 1000L)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, MOVIES_SUBFOLDER)
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { ins -> ins.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }.getOrNull()
    }

    fun screenshotsDir(context: Context): File =
        File(context.filesDir, "screenshots").apply { mkdirs() }

    fun saveScreenshot(context: Context, bitmap: Bitmap, label: String = "LUSH"): Pair<File, Uri?> {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(screenshotsDir(context), "${label}_$stamp.png")
        file.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, file.name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.DATE_ADDED, System.currentTimeMillis() / 1000L)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, PICTURES_SUBFOLDER)
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val outUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching null
            resolver.openOutputStream(outUri)?.use { out ->
                FileInputStream(file).use { ins -> ins.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(outUri, values, null, null)
            }
            outUri
        }.getOrNull()
        return file to uri
    }

    fun inspectVideo(file: File): SavedMediaInfo {
        var durationMs = 0L
        var resText = ""
        runCatching {
            val mmr = MediaMetadataRetriever()
            mmr.setDataSource(file.absolutePath)
            durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val w = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            val h = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            if (w != null && h != null) resText = "${w}×${h}"
            mmr.release()
        }
        return SavedMediaInfo(
            file = file,
            name = file.name,
            sizeBytes = file.length(),
            lastModifiedMs = file.lastModified(),
            durationMs = durationMs,
            resolutionText = resText
        )
    }

    fun loadVideoThumbnail(file: File): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            android.media.ThumbnailUtils.createVideoThumbnail(file, Size(240, 135), null)
        } else {
            @Suppress("DEPRECATION")
            android.media.ThumbnailUtils.createVideoThumbnail(
                file.absolutePath,
                MediaStore.Images.Thumbnails.MINI_KIND
            )
        }
    }.getOrNull()
}
