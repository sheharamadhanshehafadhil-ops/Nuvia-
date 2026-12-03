package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

fun getDisplayNameFromUri(context: Context, uri: Uri): String? {
    if (uri.scheme == "content") {
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx != -1) return cursor.getString(idx)
                }
            }
        } catch (_: Exception) {}
    }
    return uri.lastPathSegment
}
