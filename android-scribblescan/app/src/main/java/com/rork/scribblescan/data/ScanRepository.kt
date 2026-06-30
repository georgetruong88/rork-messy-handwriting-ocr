package com.rork.scribblescan.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

/**
 * Owns local persistence of scan history and all bitmap I/O (decoding picked
 * images, EXIF-correcting orientation, downscaling for upload, and saving copies).
 */
class ScanRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("scribblescan_history", Context.MODE_PRIVATE)
    private val imagesDir: File by lazy {
        File(context.filesDir, "scans").apply { mkdirs() }
    }
    private val json = Json { ignoreUnknownKeys = true }

    fun loadHistory(): List<ScanResult> {
        val stored = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            json.decodeFromString(ListSerializer, stored)
                .sortedByDescending { it.createdAt }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load history: ${e.message}")
            emptyList()
        }
    }

    private fun saveHistory(items: List<ScanResult>) {
        try {
            prefs.edit().putString(KEY_HISTORY, json.encodeToString(ListSerializer, items)).apply()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save history: ${e.message}")
        }
    }

    fun addScan(scan: ScanResult): List<ScanResult> {
        val updated = (listOf(scan) + loadHistory()).distinctBy { it.id }
        saveHistory(updated)
        return updated.sortedByDescending { it.createdAt }
    }

    fun deleteScan(id: String): List<ScanResult> {
        val remaining = loadHistory().filterNot { it.id == id }
        loadHistory().firstOrNull { it.id == id }?.let { runCatching { File(it.imagePath).delete() } }
        saveHistory(remaining)
        return remaining
    }

    /** Decode and EXIF-correct a picked image into an upload-ready bitmap. */
    suspend fun loadBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
            val orientation = bytes.inputStream().use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }
            rotateForExif(bitmap, orientation)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load bitmap: ${e.message}")
            null
        }
    }

    /** Downscale + JPEG-encode to base64, staying well under the proxy body limit. */
    suspend fun toBase64(bitmap: Bitmap): String = withContext(Dispatchers.Default) {
        val scaled = downscale(bitmap, MAX_DIMENSION)
        val stream = ByteArrayOutputStream()
        var quality = 88
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, stream)
        while (stream.size() > MAX_BYTES && quality > 45) {
            stream.reset()
            quality -= 12
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, stream)
        }
        Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    /** Persist a copy of the scanned page and return its absolute path. */
    suspend fun saveImage(bitmap: Bitmap, id: String): String = withContext(Dispatchers.IO) {
        val file = File(imagesDir, "$id.jpg")
        val scaled = downscale(bitmap, MAX_DIMENSION)
        file.outputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        file.absolutePath
    }

    fun newId(): String = UUID.randomUUID().toString()

    private fun downscale(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / largest
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt(),
            (bitmap.height * ratio).toInt(),
            true,
        )
    }

    private fun rotateForExif(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    companion object {
        private const val TAG = "ScanRepository"
        private const val KEY_HISTORY = "history_v1"
        private const val MAX_DIMENSION = 2000
        private const val MAX_BYTES = 3_200_000
        private val ListSerializer =
            kotlinx.serialization.builtins.ListSerializer(ScanResult.serializer())
    }
}
