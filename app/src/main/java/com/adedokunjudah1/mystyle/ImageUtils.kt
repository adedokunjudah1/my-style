package com.adedokunjudah1.mystyle

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

object ImageUtils {

    /** Decodes an image stream, applies EXIF rotation and scales so the longest side is at most [maxDim]. */
    private fun decodeSampled(open: () -> InputStream?, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        } catch (_: Exception) {
            return null
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        val big = max(bounds.outWidth, bounds.outHeight)
        while (big / (sample * 2) >= maxDim) sample *= 2

        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = try {
            open()?.use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (_: Exception) {
            null
        } ?: return null

        var rotation = 0
        try {
            open()?.use { stream ->
                val exif = ExifInterface(stream)
                rotation = when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            }
        } catch (_: Exception) {
            // No EXIF data: keep the decoded bitmap as is.
        }

        val oriented = if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        } else decoded

        val side = max(oriented.width, oriented.height)
        if (side > maxDim) {
            val scale = maxDim.toFloat() / side
            val w = max(1, (oriented.width * scale).roundToInt())
            val h = max(1, (oriented.height * scale).roundToInt())
            return Bitmap.createScaledBitmap(oriented, w, h, true)
        }
        return oriented
    }

    private fun writeJpeg(bitmap: Bitmap, file: File): Boolean {
        return try {
            file.parentFile?.mkdirs()
            FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out) }
        } catch (_: Exception) {
            false
        }
    }

    /** Copies an incoming (gallery / share) image into app storage as a JPEG, max side [maxDim], quality 85. */
    fun saveSourceFromUri(context: Context, uri: Uri, maxDim: Int = 1024): String? {
        val bitmap = decodeSampled({
            try {
                context.contentResolver.openInputStream(uri)
            } catch (_: Exception) {
                null
            }
        }, maxDim) ?: return null
        val dir = File(context.filesDir, "sources").apply { mkdirs() }
        val file = File(dir, "src_${UUID.randomUUID()}.jpg")
        val ok = writeJpeg(bitmap, file)
        bitmap.recycle()
        return if (ok) file.absolutePath else null
    }

    /** Normalizes a camera photo file into app storage as a JPEG, max side [maxDim], quality 85. */
    fun saveSourceFromFile(context: Context, path: String, maxDim: Int = 1024): String? {
        val source = File(path)
        if (!source.exists()) return null
        val bitmap = decodeSampled({ try { FileInputStream(source) } catch (_: Exception) { null } }, maxDim) ?: return null
        val dir = File(context.filesDir, "sources").apply { mkdirs() }
        val file = File(dir, "src_${UUID.randomUUID()}.jpg")
        val ok = writeJpeg(bitmap, file)
        bitmap.recycle()
        if (ok && source.absolutePath != file.absolutePath && source.parentFile?.name == "camera") {
            source.delete()
        }
        return if (ok) file.absolutePath else null
    }

    /** Encodes a stored source image for upload: max side [maxDim], JPEG quality 85. */
    fun encodeForUpload(file: File, maxDim: Int): ByteArray? {
        if (!file.exists()) return null
        val bitmap = decodeSampled({ try { FileInputStream(file) } catch (_: Exception) { null } }, maxDim) ?: return null
        return try {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        } catch (_: Exception) {
            null
        } finally {
            bitmap.recycle()
        }
    }

    /**
     * Output size for the model. Square mode gives 1024x1024.
     * Keep-aspect mode scales the source so the longest side is 1024, rounded to multiples of 8.
     */
    fun outputDimensions(sourceFile: File, square: Boolean): Pair<Int, Int> {
        if (square) return Pair(1024, 1024)
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            if (sourceFile.exists()) BitmapFactory.decodeFile(sourceFile.absolutePath, opts)
        } catch (_: Exception) {
            // Use defaults below.
        }
        val w0 = opts.outWidth
        val h0 = opts.outHeight
        if (w0 <= 0 || h0 <= 0) return Pair(1024, 1024)
        val side = max(w0, h0)
        val scale = 1024f / side
        fun snap(v: Float): Int {
            val n = ((v + 4f) / 8f).toInt() * 8
            return n.coerceIn(256, 1024)
        }
        return Pair(snap(w0 * scale), snap(h0 * scale))
    }

    fun saveResult(context: Context, jobId: String, bytes: ByteArray): String? {
        return try {
            val dir = File(context.filesDir, "results").apply { mkdirs() }
            val file = File(dir, "res_$jobId.jpg")
            FileOutputStream(file).use { it.write(bytes) }
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun deleteFile(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val f = File(path)
            if (f.exists()) f.delete()
        } catch (_: Exception) {
            // Nothing else to do.
        }
    }

    /** Saves a JPEG file to the shared Gallery (Pictures/My Style). */
    fun saveToGallery(context: Context, file: File): Boolean {
        if (!file.exists()) return false
        return try {
            val name = "MyStyle_${System.currentTimeMillis()}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/My Style")
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            val copied = resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
                true
            } ?: false
            if (!copied) resolver.delete(uri, null, null)
            copied
        } catch (_: Exception) {
            false
        }
    }

    fun shareImage(context: Context, file: File) {
        if (!file.exists()) return
        try {
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share image"))
        } catch (_: Exception) {
            // Sharing is optional; ignore failures.
        }
    }
}
