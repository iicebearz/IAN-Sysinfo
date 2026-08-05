package com.ian.sysinfo.util.tools.compressor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream

class ImageCompressor(private val context: Context) {

    data class ImageInfo(
        val width: Int,
        val height: Int,
        val size: Long,
        val mime: String?,
        val name: String?
    )

    data class ImageConfig(
        val quality: Int = 80,
        val maxWidth: Int = 1920,
        val maxHeight: Int = 1920
    )

    fun getInfo(uri: Uri): ImageInfo {
        var width = 0
        var height = 0
        var size = 0L
        var mime: String? = null
        var name: String? = null

        try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { size = it.statSize }

            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            width = opts.outWidth
            height = opts.outHeight
            mime = opts.outMimeType

            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx != -1) name = cursor.getString(idx)
                }
            }
        } catch (_: Exception) {}

        return ImageInfo(width, height, size, mime, name)
    }

    fun compress(
        uri: Uri,
        config: ImageConfig,
        onComplete: (Uri, Long) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            // Decode bounds
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }

            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) {
                onError("Invalid image dimensions")
                return
            }

            // Calculate sample size for efficient decoding
            var sampleSize = 1
            while (origW / sampleSize > config.maxWidth * 2 || origH / sampleSize > config.maxHeight * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: run {
                onError("Failed to decode image")
                return
            }

            // Fix rotation from EXIF
            val rotated = fixRotation(uri, bitmap)

            // Scale to fit max dimensions
            val scaled = scaleDown(rotated, config.maxWidth, config.maxHeight)
            if (scaled !== rotated) rotated.recycle()

            // Compress
            val baseName = (getInfo(uri).name?.substringBeforeLast(".") ?: "Compressed_${System.currentTimeMillis()}")
            val outputFile = File(context.cacheDir, "compressed_images").also { it.mkdirs() }
                .let { File(it, "${baseName}_Compressed.jpg") }

            FileOutputStream(outputFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, config.quality, out)
            }
            scaled.recycle()

            val finalSize = outputFile.length()
            onComplete(Uri.fromFile(outputFile), finalSize)
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Image compression failed")
        }
    }

    private fun fixRotation(uri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
                val degrees = when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> return@use null
                }
                if (degrees != 0f) {
                    val matrix = Matrix().apply { postRotate(degrees) }
                    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                    if (rotated !== bitmap) bitmap.recycle()
                    rotated
                } else null
            } ?: bitmap
        } catch (_: Exception) { bitmap }
    }

    private fun scaleDown(bitmap: Bitmap, maxW: Int, maxH: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxW && h <= maxH) return bitmap
        val ratio = minOf(maxW.toFloat() / w, maxH.toFloat() / h)
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
