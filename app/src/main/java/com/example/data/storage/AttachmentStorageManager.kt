package com.example.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.example.domain.model.AttachmentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class StoredFileResult(
    val fileName: String,
    val storedRelativePath: String,
    val thumbnailRelativePath: String?,
    val mimeType: String,
    val attachmentType: AttachmentType,
    val fileSizeBytes: Long
)

class AttachmentStorageManager(private val context: Context) {

    val attachmentsRoot: File
        get() = File(context.filesDir, "attachments").apply { if (!exists()) mkdirs() }

    val thumbnailsRoot: File
        get() = File(attachmentsRoot, "thumbs").apply { if (!exists()) mkdirs() }

    val cameraTempDir: File
        get() = File(context.cacheDir, "camera_temp").apply { if (!exists()) mkdirs() }

    fun resolveFile(relativePath: String): File = File(attachmentsRoot, relativePath)

    fun resolveThumbnailOrOriginal(storedRelativePath: String, thumbnailRelativePath: String?): File {
        if (!thumbnailRelativePath.isNullOrBlank()) {
            val thumb = File(attachmentsRoot, thumbnailRelativePath)
            if (thumb.exists()) return thumb
        }
        return File(attachmentsRoot, storedRelativePath)
    }

    fun createCameraTempFile(): File {
        return File(cameraTempDir, "cam_${UUID.randomUUID()}.jpg")
    }

    suspend fun importUri(uri: Uri, forcedType: AttachmentType? = null): StoredFileResult =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val rawMime = resolver.getType(uri) ?: guessMimeFromUri(uri)
            val originalName = queryDisplayName(uri) ?: "file_${System.currentTimeMillis()}"
            val isImage = forcedType == AttachmentType.IMAGE || rawMime.startsWith("image/")
            val ext = resolveExtension(originalName, rawMime, isImage)
            val storedName = "att_${UUID.randomUUID()}.$ext"
            val destFile = File(attachmentsRoot, storedName)

            if (isImage) {
                val compressedOk = compressImageFromUri(uri, destFile, rawMime)
                if (!compressedOk) {
                    copyUriRaw(uri, destFile)
                }
            } else {
                copyUriRaw(uri, destFile)
            }

            val finalSize = destFile.length()
            val thumbRelPath = if (isImage) {
                generateThumbnail(destFile, "thumbs/thumb_${UUID.randomUUID()}.jpg")
            } else {
                null
            }

            StoredFileResult(
                fileName = originalName,
                storedRelativePath = storedName,
                thumbnailRelativePath = thumbRelPath,
                mimeType = rawMime,
                attachmentType = if (isImage) AttachmentType.IMAGE else AttachmentType.DOCUMENT,
                fileSizeBytes = finalSize
            )
        }

    suspend fun importLocalFile(sourceFile: File, displayName: String, mimeType: String): StoredFileResult =
        withContext(Dispatchers.IO) {
            val isImage = mimeType.startsWith("image/")
            val ext = sourceFile.extension.ifBlank { if (isImage) "jpg" else "bin" }
            val storedName = "att_${UUID.randomUUID()}.$ext"
            val destFile = File(attachmentsRoot, storedName)

            if (isImage) {
                val compressed = compressImageFile(sourceFile, destFile, mimeType)
                if (!compressed) {
                    sourceFile.copyTo(destFile, overwrite = true)
                }
            } else {
                sourceFile.copyTo(destFile, overwrite = true)
            }

            val thumbRelPath = if (isImage) {
                generateThumbnail(destFile, "thumbs/thumb_${UUID.randomUUID()}.jpg")
            } else null

            StoredFileResult(
                fileName = displayName,
                storedRelativePath = storedName,
                thumbnailRelativePath = thumbRelPath,
                mimeType = mimeType,
                attachmentType = if (isImage) AttachmentType.IMAGE else AttachmentType.DOCUMENT,
                fileSizeBytes = destFile.length()
            )
        }

    fun deleteStoredFiles(storedRelativePath: String, thumbnailRelativePath: String?) {
        runCatching {
            val main = File(attachmentsRoot, storedRelativePath)
            if (main.exists()) main.delete()
            if (!thumbnailRelativePath.isNullOrBlank()) {
                val thumb = File(attachmentsRoot, thumbnailRelativePath)
                if (thumb.exists()) thumb.delete()
            }
        }
    }

    fun calculateTotalStorageBytes(): Long {
        fun folderSize(dir: File): Long {
            if (!dir.exists()) return 0L
            return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }
        return folderSize(attachmentsRoot)
    }

    private fun copyUriRaw(uri: Uri, destFile: File) {
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        } ?: error("دسترسی به فایل انتخاب‌شده امکان‌پذیر نیست")
    }

    private fun compressImageFromUri(uri: Uri, destFile: File, mimeType: String): Boolean {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 1920, 1920)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return false
            saveCompressedBitmap(bitmap, destFile, mimeType)
            bitmap.recycle()
            true
        }.getOrDefault(false)
    }

    private fun compressImageFile(sourceFile: File, destFile: File, mimeType: String): Boolean {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 1920, 1920)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOpts) ?: return false
            saveCompressedBitmap(bitmap, destFile, mimeType)
            bitmap.recycle()
            true
        }.getOrDefault(false)
    }

    private fun saveCompressedBitmap(bitmap: Bitmap, destFile: File, mimeType: String) {
        val format = when {
            mimeType.contains("png", ignoreCase = true) -> Bitmap.CompressFormat.PNG
            mimeType.contains("webp", ignoreCase = true) -> Bitmap.CompressFormat.WEBP_LOSSY
            else -> Bitmap.CompressFormat.JPEG
        }
        FileOutputStream(destFile).use { out ->
            bitmap.compress(format, 85, out)
        }
    }

    private fun generateThumbnail(imageFile: File, thumbRelativePath: String): String? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(imageFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 360, 360)
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = BitmapFactory.decodeFile(imageFile.absolutePath, opts) ?: return null
            val thumbFile = File(attachmentsRoot, thumbRelativePath)
            thumbFile.parentFile?.mkdirs()
            FileOutputStream(thumbFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 78, out)
            }
            bitmap.recycle()
            thumbRelativePath
        }.getOrNull()
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (height > reqH || width > reqW) {
            val halfH = height / 2
            val halfW = width / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun queryDisplayName(uri: Uri): String? {
        if (uri.scheme == "file") return File(uri.path ?: "").name
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    private fun guessMimeFromUri(uri: Uri): String {
        val ext = MimeTypeMap.getFileExtensionFromUrl(uri.toString())
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext?.lowercase())
            ?: "application/octet-stream"
    }

    private fun resolveExtension(name: String, mimeType: String, isImage: Boolean): String {
        val fromName = name.substringAfterLast('.', "").lowercase()
        if (fromName.isNotBlank() && fromName.length <= 6) return fromName
        val fromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
        if (!fromMime.isNullOrBlank()) return fromMime
        return if (isImage) "jpg" else "bin"
    }
}
