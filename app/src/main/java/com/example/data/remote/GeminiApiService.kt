package com.example.data.remote

import android.content.Context
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream

/**
 * Helper utilities for media encoding.
 * All Gemini AI requests route through Firebase AI Logic (keyless App Check)
 * or Admin-configured server-side gateways via GeminiRequestCoordinator.
 */
object GeminiApiClient {

    fun isUsingKeylessFirebaseAi(): Boolean = true

    suspend fun uriToBase64(context: Context, uri: Uri): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val bytes = inputStream?.readBytes() ?: return@withContext null
            val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            Pair(mimeType, base64)
        } catch (_: Exception) {
            null
        }
    }
}

