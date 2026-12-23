package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageStorageHelper {

    private const val ILLUSTRATIONS_DIR = "illustrations"
    private const val MAX_DIMENSION_PX = 1600

    suspend fun saveIllustrationFromUri(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, ILLUSTRATIONS_DIR).apply { mkdirs() }
                val destFile = File(dir, "img_${UUID.randomUUID()}.jpg")

                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                }

                val sampleSize = calculateInSampleSize(
                    boundsOptions.outWidth,
                    boundsOptions.outHeight,
                    MAX_DIMENSION_PX,
                    MAX_DIMENSION_PX
                )

                val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                }

                if (bitmap != null) {
                    FileOutputStream(destFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                    }
                    bitmap.recycle()
                    destFile.absolutePath
                } else {
                    // Fallback: raw stream copy if BitmapFactory couldn't decode directly
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output)
                        }
                    } ?: return@withContext null
                    destFile.absolutePath
                }
            } catch (_: Exception) {
                null
            }
        }

    suspend fun saveIllustrationBitmap(context: Context, bitmap: Bitmap): String? =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, ILLUSTRATIONS_DIR).apply { mkdirs() }
                val destFile = File(dir, "ai_${UUID.randomUUID()}.png")
                FileOutputStream(destFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
                }
                destFile.absolutePath
            } catch (_: Exception) {
                null
            }
        }

    fun deleteIllustrationIfOwned(context: Context, imagePath: String) {
        if (imagePath.isBlank()) return
        runCatching {
            val dir = File(context.filesDir, ILLUSTRATIONS_DIR).canonicalFile
            val target = File(imagePath).canonicalFile
            if (target.parentFile == dir && target.exists()) {
                target.delete()
            }
        }
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        if (width <= 0 || height <= 0) return 1
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
