package com.alex.gestor3d.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object StoreLogoManager {
    private const val LOGO_FILENAME = "store_logo.png"
    private const val MAX_DIMENSION_PX = 400

    fun getLogoFile(context: Context): File = File(context.filesDir, LOGO_FILENAME)

    fun hasLogo(context: Context): Boolean = getLogoFile(context).exists()

    fun loadLogoBitmap(context: Context): Bitmap? {
        val file = getLogoFile(context)
        if (!file.exists()) return null
        return try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    fun saveResizedPngFromUri(context: Context, uri: Uri): Boolean {
        return try {
            val original = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input)
            } ?: return false

            val maxSide = max(original.width, original.height)
            val finalBitmap = if (maxSide > MAX_DIMENSION_PX) {
                val scale = MAX_DIMENSION_PX.toFloat() / maxSide.toFloat()
                val newW = (original.width * scale).roundToInt().coerceAtLeast(1)
                val newH = (original.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(original, newW, newH, true).also {
                    if (it !== original) original.recycle()
                }
            } else {
                original
            }

            FileOutputStream(getLogoFile(context)).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            if (!finalBitmap.isRecycled) finalBitmap.recycle()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun deleteLogo(context: Context): Boolean {
        val file = getLogoFile(context)
        return if (file.exists()) file.delete() else false
    }

    fun encodeLogoToBase64(context: Context): String {
        val file = getLogoFile(context)
        if (!file.exists()) return ""
        return try {
            Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        } catch (_: Exception) {
            ""
        }
    }

    fun restoreLogoFromBase64(context: Context, base64: String) {
        if (base64.isBlank()) return
        try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            if (bytes.isNotEmpty()) {
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bmp != null) {
                    FileOutputStream(getLogoFile(context)).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
                    }
                    bmp.recycle()
                }
            }
        } catch (_: Exception) {
        }
    }
}
