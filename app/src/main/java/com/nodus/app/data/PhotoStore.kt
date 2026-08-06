package com.nodus.app.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID

/** Copies image URIs (e.g. from the photo picker) into app-private storage. */
class PhotoStore(private val context: Context) {

    val imagesDir: File
        get() = File(context.filesDir, "images").apply { mkdirs() }

    fun importFromUri(uri: Uri): String? {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return null
            val name = "${UUID.randomUUID()}.img"
            val file = File(imagesDir, name)
            file.writeBytes(bytes)
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}