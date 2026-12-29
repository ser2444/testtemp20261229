package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Handles offline storage of check-in photos inside app-internal storage
 * (`filesDir/checkin_photos/`), ensuring photos remain available offline
 * without requiring any broad storage permissions.
 */
class PhotoStorageHelper(private val context: Context) {

    private val photosDir: File
        get() = File(context.filesDir, "checkin_photos").apply { if (!exists()) mkdirs() }

    private val tempCameraDir: File
        get() = File(context.cacheDir, "camera_temp").apply { if (!exists()) mkdirs() }

    fun createCameraCaptureUri(): Pair<File, Uri> {
        val tempFile = File(tempCameraDir, "capture_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile,
        )
        return tempFile to uri
    }

    suspend fun savePhotoFromFile(sourceFile: File): String? = withContext(Dispatchers.IO) {
        if (!sourceFile.exists() || sourceFile.length() == 0L) return@withContext null
        try {
            val rotation = readRotationFromFile(sourceFile)
            val savedPath = compressAndSaveStream(
                openStream = { sourceFile.inputStream() },
                rotationDegrees = rotation,
            )
            sourceFile.delete()
            savedPath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun savePhotoFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val rotation = context.contentResolver.openInputStream(uri)?.use { stream ->
                readRotationFromStream(stream)
            } ?: 0f
            compressAndSaveStream(
                openStream = { context.contentResolver.openInputStream(uri) },
                rotationDegrees = rotation,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun readRotationFromFile(file: File): Float {
        return try {
            exifToDegrees(ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            ))
        } catch (_: Exception) {
            0f
        }
    }

    private fun readRotationFromStream(stream: InputStream): Float {
        return try {
            exifToDegrees(ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            ))
        } catch (_: Exception) {
            0f
        }
    }

    private fun exifToDegrees(orientation: Int): Float = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }

    private fun compressAndSaveStream(
        openStream: () -> InputStream?,
        rotationDegrees: Float,
    ): String? {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream()?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        } ?: return null

        val maxDim = 1280
        var sampleSize = 1
        while (boundsOptions.outWidth / sampleSize > maxDim ||
            boundsOptions.outHeight / sampleSize > maxDim
        ) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = openStream()?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val transformedBitmap = scaleAndRotateIfNeeded(bitmap, maxDim, rotationDegrees)
        val outputFile = File(photosDir, "checkin_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
        FileOutputStream(outputFile).use { out ->
            transformedBitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }
        if (transformedBitmap !== bitmap) {
            bitmap.recycle()
        }
        transformedBitmap.recycle()
        return outputFile.absolutePath
    }

    private fun scaleAndRotateIfNeeded(
        source: Bitmap,
        maxDim: Int,
        rotationDegrees: Float,
    ): Bitmap {
        val w = source.width
        val h = source.height
        val needsScale = w > maxDim || h > maxDim
        val needsRotate = rotationDegrees != 0f
        if (!needsScale && !needsRotate) return source
        val matrix = Matrix().apply {
            if (needsScale) {
                val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
                postScale(scale, scale)
            }
            if (needsRotate) {
                postRotate(rotationDegrees)
            }
        }
        return Bitmap.createBitmap(source, 0, 0, w, h, matrix, true)
    }

    suspend fun deletePhoto(photoPath: String?) = withContext(Dispatchers.IO) {
        if (photoPath.isNullOrBlank()) return@withContext
        try {
            val file = File(photoPath)
            if (file.exists() && file.absolutePath.startsWith(photosDir.absolutePath)) {
                file.delete()
            }
        } catch (_: Exception) {
            // Safe ignore
        }
    }
}
