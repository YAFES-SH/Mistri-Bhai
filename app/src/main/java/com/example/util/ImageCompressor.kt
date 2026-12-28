package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ImageCompressor {
    private const val MAX_DIMENSION_PX = 400
    private const val MAX_RAW_BYTES = 148_000 // safely under 200 KB & Firestore 210k char Base64 rule

    suspend fun compressToDataUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                // First pass bounds decode
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, boundsOpts)
                }
                val rawW = boundsOpts.outWidth
                val rawH = boundsOpts.outHeight
                if (rawW <= 0 || rawH <= 0) {
                    return@withContext Result.failure(IllegalArgumentException("Invalid image"))
                }

                var sampleSize = 1
                while (max(rawW / sampleSize, rawH / sampleSize) > MAX_DIMENSION_PX * 2) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@withContext Result.failure(IllegalArgumentException("Failed to decode image"))

                val scale = MAX_DIMENSION_PX.toFloat() / max(decoded.width, decoded.height).toFloat()
                val resized = if (scale < 1f) {
                    val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
                    val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it != decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                var quality = 82
                var bytes: ByteArray
                do {
                    val out = ByteArrayOutputStream()
                    resized.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    bytes = out.toByteArray()
                    quality -= 10
                } while (bytes.size > MAX_RAW_BYTES && quality >= 30)

                resized.recycle()

                if (bytes.size > MAX_RAW_BYTES) {
                    return@withContext Result.failure(IllegalStateException("Image too large after compression"))
                }

                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                Result.success("data:image/jpeg;base64,$encoded")
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun decodeDataUri(dataUri: String?): Bitmap? {
        if (dataUri.isNullOrBlank()) return null
        return try {
            val base64 = dataUri.substringAfter("base64,", "")
            if (base64.isEmpty()) return null
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
