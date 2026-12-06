package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.UUID

/**
 * Copies user-selected Android Photo Picker content:// URIs into app-private internal storage
 * (filesDir/proof_photos) and handles compressed JPEG encoding/materialization for cross-device
 * Firestore sync without requiring broad external storage permissions.
 */
object ProofPhotoStorageHelper {

    private const val FOLDER_NAME = "proof_photos"

    private fun canonicalProofPrefix(context: Context): String {
        val proofDir = File(context.applicationContext.filesDir, FOLDER_NAME)
        val canonical = runCatching { proofDir.canonicalPath }.getOrElse { proofDir.absolutePath }
        return if (canonical.endsWith(File.separator)) canonical else "$canonical${File.separator}"
    }

    private fun isFileInsideProofDir(context: Context, file: File): Boolean {
        val prefix = canonicalProofPrefix(context)
        val canonicalFile = runCatching { file.canonicalPath }.getOrNull() ?: return false
        return canonicalFile.startsWith(prefix)
    }

    suspend fun copyPickerUriToInternalStorage(
        context: Context,
        sourceUri: Uri
    ): String? = withContext(Dispatchers.IO) {
        val raw = sourceUri.toString().trim()
        if (raw.startsWith("http://", ignoreCase = true) ||
            raw.startsWith("https://", ignoreCase = true) ||
            raw.startsWith("javascript:", ignoreCase = true) ||
            raw.startsWith("data:", ignoreCase = true)
        ) {
            return@withContext null
        }

        val appContext = context.applicationContext
        if (sourceUri.scheme.equals("file", ignoreCase = true)) {
            val filePath = sourceUri.path ?: return@withContext null
            val candidate = File(filePath)
            if (isFileInsideProofDir(appContext, candidate) && candidate.exists() && candidate.length() > 0L) {
                return@withContext Uri.fromFile(candidate.canonicalFile).toString()
            }
        }

        val proofDir = File(appContext.filesDir, FOLDER_NAME).apply {
            if (!exists()) mkdirs()
        }
        val ext = resolveExtension(appContext, sourceUri)
        val outFile = File(proofDir, "proof_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$ext")

        return@withContext runCatching {
            appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
                Uri.fromFile(outFile).toString()
            }
        }.getOrNull()
    }

    fun extractPhotoId(uriString: String): String {
        val trimmed = uriString.trim()
        if (trimmed.isBlank()) return "pf_empty"
        val pathPart = runCatching { Uri.parse(trimmed).path }.getOrNull().orEmpty().ifBlank { trimmed }
        val fileName = pathPart.substringAfterLast('/').substringBefore('?')
        val stem = fileName.substringBeforeLast('.')
        if ((stem.startsWith("proof_") || stem.startsWith("cloud_") || stem.startsWith("pf_")) &&
            stem.matches(Regex("^[a-zA-Z0-9_\\-]{4,80}$"))
        ) {
            return stem
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(trimmed.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "pf_${hex.take(24)}"
    }

    fun isReadableLocalPhoto(uriString: String): Boolean {
        val trimmed = uriString.trim()
        if (trimmed.isBlank()) return false
        return when {
            trimmed.startsWith("file://", ignoreCase = true) -> {
                val path = runCatching { Uri.parse(trimmed).path }.getOrNull() ?: return false
                path.contains("/$FOLDER_NAME/") && File(path).let { it.exists() && it.length() > 0L }
            }
            trimmed.startsWith("/") -> trimmed.contains("/$FOLDER_NAME/") && File(trimmed).let { it.exists() && it.length() > 0L }
            trimmed.startsWith("content://", ignoreCase = true) -> true
            else -> false
        }
    }

    fun isCloudCachedPhotoPresent(context: Context, uriString: String): Boolean {
        val photoId = extractPhotoId(uriString)
        val proofDir = File(context.applicationContext.filesDir, FOLDER_NAME)
        val candidate = File(proofDir, "$photoId.jpg")
        return candidate.exists() && candidate.length() > 0L
    }

    fun resolveDisplayModel(context: Context, uriString: String): Any? {
        val trimmed = uriString.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("javascript:", ignoreCase = true) ||
            trimmed.startsWith("data:", ignoreCase = true)
        ) {
            return null
        }

        if (trimmed.startsWith("file://", ignoreCase = true)) {
            val path = runCatching { Uri.parse(trimmed).path }.getOrNull()
            if (!path.isNullOrBlank()) {
                val directFile = File(path)
                if (isFileInsideProofDir(context, directFile) && directFile.exists() && directFile.length() > 0L) {
                    return directFile
                }
            }
        } else if (trimmed.startsWith("/")) {
            val directFile = File(trimmed)
            if (isFileInsideProofDir(context, directFile) && directFile.exists() && directFile.length() > 0L) {
                return directFile
            }
        }

        val photoId = extractPhotoId(trimmed)
        val proofDir = File(context.applicationContext.filesDir, FOLDER_NAME)
        val cachedJpg = File(proofDir, "$photoId.jpg")
        if (isFileInsideProofDir(context, cachedJpg) && cachedJpg.exists() && cachedJpg.length() > 0L) {
            return cachedJpg
        }
        return resolveDisplayModel(trimmed)
    }

    fun resolveDisplayModel(uriString: String): Any? {
        val trimmed = uriString.trim()
        return if (trimmed.startsWith("content://", ignoreCase = true)) {
            Uri.parse(trimmed)
        } else {
            null
        }
    }

    suspend fun encodeCompressedBase64(
        context: Context,
        uriString: String,
        maxDimensionPx: Int = 900,
        maxBytes: Int = 220_000
    ): String? = withContext(Dispatchers.IO) {
        val trimmed = uriString.trim()
        if (trimmed.isBlank()) return@withContext null
        val appContext = context.applicationContext

        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openByteStream(appContext, trimmed)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                val rawBytes = openByteStream(appContext, trimmed)?.use { it.readBytes() } ?: return@runCatching null
                return@runCatching if (rawBytes.isNotEmpty() && rawBytes.size <= maxBytes) {
                    Base64.encodeToString(rawBytes, Base64.NO_WRAP)
                } else null
            }

            var inSample = 1
            val largest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while ((largest / inSample) > maxDimensionPx * 2) {
                inSample *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
            var bitmap = openByteStream(appContext, trimmed)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            val maxSide = maxOf(bitmap.width, bitmap.height)
            if (maxSide > maxDimensionPx) {
                val scale = maxDimensionPx.toFloat() / maxSide.toFloat()
                val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
                val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
                if (scaled != bitmap) {
                    bitmap.recycle()
                    bitmap = scaled
                }
            }

            val qualities = intArrayOf(75, 60, 45, 32)
            var encodedBytes: ByteArray? = null
            for (q in qualities) {
                val baos = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, q, baos)
                val bytes = baos.toByteArray()
                encodedBytes = bytes
                if (bytes.size <= maxBytes) {
                    break
                }
            }
            bitmap.recycle()
            val finalBytes = encodedBytes?.takeIf { it.isNotEmpty() && it.size <= 320_000 } ?: return@runCatching null
            Base64.encodeToString(finalBytes, Base64.NO_WRAP)
        }.getOrNull()
    }

    suspend fun saveDecodedCloudPhoto(
        context: Context,
        photoId: String,
        imageBase64: String
    ): String? = withContext(Dispatchers.IO) {
        val cleanId = photoId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
        if (cleanId.isBlank() || imageBase64.isBlank()) return@withContext null
        val appContext = context.applicationContext
        val proofDir = File(appContext.filesDir, FOLDER_NAME).apply {
            if (!exists()) mkdirs()
        }
        val outFile = File(proofDir, "$cleanId.jpg")
        if (outFile.exists() && outFile.length() > 0L) {
            return@withContext Uri.fromFile(outFile).toString()
        }
        return@withContext runCatching {
            val decoded = Base64.decode(imageBase64, Base64.DEFAULT)
            if (decoded.isEmpty()) return@runCatching null
            outFile.outputStream().use { it.write(decoded) }
            Uri.fromFile(outFile).toString()
        }.getOrNull()
    }

    private fun openByteStream(context: Context, uriString: String) = when {
        uriString.startsWith("/") -> File(uriString).takeIf { it.exists() }?.inputStream()
        uriString.startsWith("file://") -> {
            val path = Uri.parse(uriString).path
            if (!path.isNullOrBlank()) File(path).takeIf { it.exists() }?.inputStream() else null
        }
        else -> runCatching { context.contentResolver.openInputStream(Uri.parse(uriString)) }.getOrNull()
    }

    private fun resolveExtension(context: Context, uri: Uri): String {
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().lowercase()
        return when {
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            else -> "jpg"
        }
    }

    fun clearAllCachedProofPhotos(context: Context) {
        val proofDir = File(context.applicationContext.filesDir, FOLDER_NAME)
        if (proofDir.exists() && proofDir.isDirectory) {
            runCatching {
                proofDir.listFiles()?.forEach { it.delete() }
            }
        }
    }
}
