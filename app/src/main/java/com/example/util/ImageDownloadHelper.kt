package com.example.util

import android.content.Context
import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ImageDownloadHelper {

    suspend fun downloadAndSaveImageToGallery(
        context: Context,
        imageUrl: String,
        prompt: String? = null
    ): Result<Uri> {
        val result = MediaDownloadManager.saveImageSourceToGallery(
            context = context,
            source = imageUrl,
            prompt = prompt
        )
        withContext(Dispatchers.Main) {
            result.onSuccess {
                Toast.makeText(
                    context,
                    "Image saved to Gallery (Pictures/NuviaAI).",
                    Toast.LENGTH_LONG
                ).show()
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    "Failed to save image: ${err.localizedMessage ?: "Unknown error"}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        return result
    }

    suspend fun shareImage(
        context: Context,
        imageUrl: String,
        prompt: String? = null
    ) {
        MediaDownloadManager.shareImageSource(
            context = context,
            source = imageUrl,
            caption = prompt
        )
    }
}
