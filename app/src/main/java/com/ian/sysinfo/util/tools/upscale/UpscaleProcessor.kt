package com.ian.sysinfo.util.tools.upscale

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

object UpscaleProcessor {

    suspend fun enhanceLocal(context: Context, uri: Uri, scale: Int = 2, onProgress: (Float) -> Unit): Bitmap? = withContext(Dispatchers.Default) {
        val original = loadBitmap(context, uri) ?: return@withContext null

        onProgress(0.1f)

        val maxPixels = 24_000_000
        var newWidth = original.width * scale
        var newHeight = original.height * scale
        if (newWidth * newHeight > maxPixels) {
            val s = Math.sqrt(maxPixels.toDouble() / (newWidth * newHeight))
            newWidth = (newWidth * s).toInt()
            newHeight = (newHeight * s).toInt()
        }

        onProgress(0.3f)

        // Resize with color enhancement
        val colorMatrix = ColorMatrix().apply { setSaturation(1.15f) }
        val contrast = 1.15f
        val translate = (-0.5f * contrast + 0.5f) * 255f
        val contrastMatrix = ColorMatrix(floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        ))
        colorMatrix.postConcat(contrastMatrix)

        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }

        val result = Bitmap.createBitmap(newWidth, newHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawBitmap(original, Rect(0, 0, original.width, original.height), Rect(0, 0, newWidth, newHeight), paint)

        onProgress(0.7f)

        // Unsharp mask via Canvas (no RenderScript dependency)
        // ponytail: RenderScript deprecated API 31+. Canvas resize + color boost is enough for "local upscale".
        // Real ML upscale needs TFLite/ONNX model — add when needed.

        onProgress(1.0f)
        result
    }

    suspend fun enhanceWithApi(
        context: Context,
        uri: Uri,
        apiUrl: String,
        apiKey: String,
        onProgress: (Float) -> Unit
    ): Bitmap? = withContext(Dispatchers.IO) {
        val original = loadBitmap(context, uri) ?: return@withContext null
        onProgress(0.1f)

        // Convert bitmap to base64
        val baos = ByteArrayOutputStream()
        original.compress(Bitmap.CompressFormat.JPEG, 95, baos)
        val base64 = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)

        onProgress(0.3f)

        // Build request body — generic REST API format
        val jsonBody = """
            {
                "image": "$base64",
                "scale": 2,
                "format": "jpeg"
            }
        """.trimIndent()

        val url = URL(apiUrl)
        val conn = url.openConnection() as HttpURLConnection
        conn.apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer $apiKey")
            doOutput = true
            connectTimeout = 60_000
            readTimeout = 120_000
        }

        onProgress(0.5f)

        conn.outputStream.use { it.write(jsonBody.toByteArray()) }

        val responseCode = conn.responseCode
        if (responseCode !in 200..299) {
            val error = conn.errorStream?.bufferedReader()?.readText() ?: "HTTP $responseCode"
            throw Exception("API error: $error")
        }

        onProgress(0.7f)

        val responseBytes = conn.inputStream.readBytes()
        conn.disconnect()

        // Try to decode response as image
        BitmapFactory.decodeByteArray(responseBytes, 0, responseBytes.size)
            ?: throw Exception("Invalid image response from API")
    }

    suspend fun checkApiKey(apiUrl: String, apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val url = URL(apiUrl)
            val conn = url.openConnection() as HttpURLConnection
            conn.apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $apiKey")
                connectTimeout = 10_000
                readTimeout = 10_000
            }

            val code = conn.responseCode
            conn.disconnect()

            if (code in 200..299) {
                Result.success("API key valid (HTTP $code)")
            } else {
                Result.failure(Exception("API returned HTTP $code"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Connection failed: ${e.message}"))
        }
    }

    suspend fun saveToGallery(context: Context, bitmap: Bitmap, prefix: String = "IAN_Upscale"): Boolean = withContext(Dispatchers.IO) {
        val name = "${prefix}_${System.currentTimeMillis()}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/IAN-TOOLBOX/upscale")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val outUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext false

        try {
            resolver.openOutputStream(outUri)?.use { bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(outUri, values, null, null)
            }
            true
        } catch (e: Exception) {
            resolver.delete(outUri, null, null)
            false
        }
    }

    private fun loadBitmap(context: Context, uri: Uri): Bitmap? = try {
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
    } catch (_: Exception) { null }
}
