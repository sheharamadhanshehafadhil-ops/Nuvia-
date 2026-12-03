package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object MediaDownloadManager {

    /**
     * Persists a generated Bitmap into internal app storage and returns its file:// URI string.
     */
    suspend fun saveBitmapToAppStorage(
        context: Context,
        bitmap: Bitmap,
        fileNamePrefix: String = "nuvia_img"
    ): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "generated_images").apply { if (!exists()) mkdirs() }
        val file = File(dir, "${fileNamePrefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        Uri.fromFile(file).toString()
    }

    /**
     * Reads raw bytes and inferred MIME type for document/audio attachments (<= 12 MB).
     */
    suspend fun readAttachmentInlineData(
        context: Context,
        sourceUri: String,
        fileName: String? = null
    ): Pair<ByteArray, String>? = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(sourceUri)
            val bytes = when {
                sourceUri.startsWith("file://") -> {
                    val path = uri.path ?: return@withContext null
                    val file = File(path)
                    if (!file.exists() || file.length() > 12 * 1024 * 1024L) return@withContext null
                    file.readBytes()
                }
                sourceUri.startsWith("/") -> {
                    val file = File(sourceUri)
                    if (!file.exists() || file.length() > 12 * 1024 * 1024L) return@withContext null
                    file.readBytes()
                }
                else -> {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val raw = stream.readBytes()
                        if (raw.size > 12 * 1024 * 1024) return@withContext null
                        raw
                    } ?: return@withContext null
                }
            }
            if (bytes.isEmpty()) return@withContext null

            val resolvedMime = context.contentResolver.getType(uri)?.takeIf { it.isNotBlank() }
                ?: inferMimeTypeFromName(fileName ?: uri.lastPathSegment.orEmpty())
            bytes to resolvedMime
        } catch (_: Exception) {
            null
        }
    }

    private fun inferMimeTypeFromName(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "pdf" -> "application/pdf"
            "txt", "md", "log" -> "text/plain"
            "csv" -> "text/csv"
            "json" -> "application/json"
            "html", "htm" -> "text/html"
            "xml" -> "text/xml"
            "mp3" -> "audio/mpeg"
            "m4a", "mp4" -> "audio/mp4"
            "wav" -> "audio/wav"
            "ogg" -> "audio/ogg"
            "aac" -> "audio/aac"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            else -> "application/octet-stream"
        }
    }

    /**
     * Loads a Bitmap safely from a file://, content://, or http(s):// source.
     */
    suspend fun loadBitmapFromSource(context: Context, source: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            when {
                source.startsWith("http://") || source.startsWith("https://") -> {
                    val conn = URL(source).openConnection() as HttpURLConnection
                    conn.connectTimeout = 25000
                    conn.readTimeout = 25000
                    conn.instanceFollowRedirects = true
                    conn.connect()
                    if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                        conn.inputStream.use { BitmapFactory.decodeStream(it) }
                    } else null
                }
                source.startsWith("file://") -> {
                    val path = Uri.parse(source).path ?: return@withContext null
                    BitmapFactory.decodeFile(path)
                }
                source.startsWith("/") -> {
                    BitmapFactory.decodeFile(source)
                }
                else -> {
                    val uri = Uri.parse(source)
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it)
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Saves a Bitmap directly to device Gallery (Pictures/NuviaAI) via MediaStore.
     */
    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        fileName: String = "NUVIA_AI_${System.currentTimeMillis()}.png"
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            var savedUri: Uri? = null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/NuviaAI")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to create MediaStore image entry."))
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: return@withContext Result.failure(IllegalStateException("Unable to open image output stream."))
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                savedUri = uri
            } else {
                val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val nuviaDir = File(picturesDir, "NuviaAI").apply { if (!exists()) mkdirs() }
                val file = File(nuviaDir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("image/png"), null)
                savedUri = Uri.fromFile(file)
            }
            savedUri?.let { Result.success(it) }
                ?: Result.failure(IllegalStateException("Image save failed."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Saves an image from a local path, content URI, or HTTP URL to device Gallery.
     */
    suspend fun saveImageSourceToGallery(
        context: Context,
        source: String,
        prompt: String? = null
    ): Result<Uri> = withContext(Dispatchers.IO) {
        val bitmap = loadBitmapFromSource(context, source)
            ?: return@withContext Result.failure(IllegalStateException("Could not load image from source."))
        saveBitmapToGallery(
            context = context,
            bitmap = bitmap,
            fileName = "NUVIA_AI_${System.currentTimeMillis()}.png"
        )
    }

    /**
     * Downloads an .mp4 video from remote URL or copies local file into Movies/NuviaAI via MediaStore.
     */
    suspend fun downloadVideoToGallery(
        context: Context,
        videoSource: String,
        fileName: String = "NUVIA_VIDEO_${System.currentTimeMillis()}.mp4"
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            if (videoSource.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("No video URL available for download."))
            }

            val bytes: ByteArray = when {
                videoSource.startsWith("http://") || videoSource.startsWith("https://") -> {
                    val conn = URL(videoSource).openConnection() as HttpURLConnection
                    conn.connectTimeout = 30000
                    conn.readTimeout = 60000
                    conn.instanceFollowRedirects = true
                    conn.connect()
                    if (conn.responseCode !in 200..299) {
                        return@withContext Result.failure(IllegalStateException("Video download failed (HTTP ${conn.responseCode})."))
                    }
                    conn.inputStream.use { it.readBytes() }
                }
                videoSource.startsWith("file://") -> {
                    val path = Uri.parse(videoSource).path
                        ?: return@withContext Result.failure(IllegalArgumentException("Invalid local video path."))
                    File(path).readBytes()
                }
                videoSource.startsWith("/") -> File(videoSource).readBytes()
                else -> {
                    context.contentResolver.openInputStream(Uri.parse(videoSource))?.use { it.readBytes() }
                        ?: return@withContext Result.failure(IllegalStateException("Could not read video stream."))
                }
            }

            if (bytes.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Downloaded video file is empty."))
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/NuviaAI")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to create MediaStore video entry."))
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                } ?: return@withContext Result.failure(IllegalStateException("Unable to open video output stream."))
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                Result.success(uri)
            } else {
                val moviesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
                val nuviaDir = File(moviesDir, "NuviaAI").apply { if (!exists()) mkdirs() }
                val file = File(nuviaDir, fileName)
                FileOutputStream(file).use { it.write(bytes) }
                MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("video/mp4"), null)
                Result.success(Uri.fromFile(file))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Shares an image (local file, content URI, or remote URL) via FileProvider without requiring storage permissions.
     */
    suspend fun shareImageSource(
        context: Context,
        source: String,
        caption: String? = null
    ) = withContext(Dispatchers.IO) {
        val bitmap = loadBitmapFromSource(context, source)
        if (bitmap != null) {
            val cacheDir = File(context.cacheDir, "images").apply { if (!exists()) mkdirs() }
            val cacheFile = File(cacheDir, "shared_nuvia_${System.currentTimeMillis()}.png")
            FileOutputStream(cacheFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile
            )
            withContext(Dispatchers.Main) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    if (!caption.isNullOrBlank()) {
                        putExtra(Intent.EXTRA_TEXT, caption)
                    }
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share NUVIA AI Image"))
            }
        } else {
            withContext(Dispatchers.Main) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, listOfNotNull(caption, source).joinToString("\n"))
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share NUVIA AI"))
            }
        }
    }
}
