package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.URI
import kotlin.math.max
import kotlin.math.min

/**
 * Handles strict MIME-checked, size-bounded Base64 encoding for local logo persistence
 * (keeping SQLite rows compact even with 100+ saved websites) and cached Bitmap decoding.
 */
object ImageBase64Util {
    private const val MAX_LOGO_DIM_PX = 256
    private const val MAX_INPUT_BYTES = 10 * 1024 * 1024 // 10 MB read safety cap
    private const val MAX_OUTPUT_BASE64_CHARS = 260_000 // ~195 KB binary cap per logo
    private const val INITIAL_JPEG_QUALITY = 85

    private val ALLOWED_IMAGE_MIMES = setOf(
        "image/png",
        "image/jpeg",
        "image/jpg",
        "image/webp"
    )

    private val ALLOWED_BASE64_PREFIXES = listOf(
        "data:image/png;base64,",
        "data:image/jpeg;base64,",
        "data:image/jpg;base64,",
        "data:image/webp;base64,"
    )

    // Keep decoded logo bitmaps cached up to 8 MB in memory for smooth 60fps scrolling.
    private val bitmapCache = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    suspend fun uriToBase64(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)?.lowercase()?.trim()
            if (mimeType != null && mimeType !in ALLOWED_IMAGE_MIMES) {
                error("Unsupported image format: $mimeType")
            }

            // Read input stream safely with a hard byte limit to avoid OOM on oversized files.
            val rawBytes = resolver.openInputStream(uri)?.use { stream ->
                readWithLimit(stream, MAX_INPUT_BYTES)
            } ?: error("Unable to read image stream")

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)

            val srcWidth = boundsOpts.outWidth
            val srcHeight = boundsOpts.outHeight
            if (srcWidth <= 0 || srcHeight <= 0) {
                error("Invalid or unsupported image data")
            }

            // Double-check decoded image MIME header.
            val decodedMime = boundsOpts.outMimeType?.lowercase()
            if (decodedMime == null || decodedMime !in ALLOWED_IMAGE_MIMES) {
                error("Unsupported image format")
            }

            var inSampleSize = 1
            while ((srcWidth / inSampleSize) > MAX_LOGO_DIM_PX * 2 ||
                (srcHeight / inSampleSize) > MAX_LOGO_DIM_PX * 2
            ) {
                inSampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val rawBitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: error("Failed to decode image")

            val scaledBitmap = scaleAndCropSquare(rawBitmap, MAX_LOGO_DIM_PX)
            if (scaledBitmap !== rawBitmap) {
                rawBitmap.recycle()
            }

            val result = compressWithinBudget(scaledBitmap)
            scaledBitmap.recycle()
            result
        }
    }

    private fun readWithLimit(stream: java.io.InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                error("Image file is too large")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun compressWithinBudget(bitmap: Bitmap): String {
        val out = ByteArrayOutputStream()
        if (bitmap.hasAlpha()) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            val pngData = "data:image/png;base64," +
                Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (pngData.length <= MAX_OUTPUT_BASE64_CHARS) {
                return pngData
            }
        }

        // Fall back to progressive JPEG compression so every logo stays compact locally.
        var quality = INITIAL_JPEG_QUALITY
        while (quality >= 40) {
            out.reset()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val candidate = "data:image/jpeg;base64," +
                Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (candidate.length <= MAX_OUTPUT_BASE64_CHARS) {
                return candidate
            }
            quality -= 15
        }
        val finalCandidate = "data:image/jpeg;base64," +
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        if (finalCandidate.length > MAX_OUTPUT_BASE64_CHARS) {
            error("Compressed logo exceeds storage limit")
        }
        return finalCandidate
    }

    private val BASE64_PAYLOAD_REGEX = Regex("^[A-Za-z0-9+/=\\s]+$")

    fun isSafeBase64Image(base64Data: String?): Boolean {
        if (base64Data.isNullOrBlank()) return false
        if (base64Data.length > MAX_OUTPUT_BASE64_CHARS * 2) return false
        val lower = base64Data.lowercase()
        if (ALLOWED_BASE64_PREFIXES.none { lower.startsWith(it) }) return false
        val payload = base64Data.substringAfter("base64,", missingDelimiterValue = "")
        return payload.isNotEmpty() && BASE64_PAYLOAD_REGEX.matches(payload)
    }

    fun decodeBase64Bitmap(base64Data: String?): Bitmap? {
        if (!isSafeBase64Image(base64Data)) return null
        val nonNull = base64Data ?: return null
        val cacheKey = nonNull.hashCode().toString() + "_" + nonNull.length
        bitmapCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return cached
        }

        return try {
            val payload = nonNull.substringAfter("base64,", missingDelimiterValue = "")
            if (payload.isEmpty()) return null
            val bytes = Base64.decode(payload, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.also { bmp ->
                bitmapCache.put(cacheKey, bmp)
            }
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    private fun scaleAndCropSquare(source: Bitmap, targetSize: Int): Bitmap {
        val w = source.width
        val h = source.height
        val minEdge = min(w, h)
        if (minEdge <= targetSize && w == h) return source

        val cropX = (w - minEdge) / 2
        val cropY = (h - minEdge) / 2
        val scale = targetSize.toFloat() / max(minEdge, 1).toFloat()
        val matrix = Matrix().apply {
            if (scale < 1f) {
                postScale(scale, scale)
            }
        }
        return Bitmap.createBitmap(source, cropX, cropY, minEdge, minEdge, matrix, true)
    }
}

object InputSanitizer {
    private const val MAX_NAME_LENGTH = 100
    private val SCRIPT_BLOCK_REGEX = Regex("<script\\b[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val STYLE_BLOCK_REGEX = Regex("<style\\b[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val HTML_TAG_REGEX = Regex("<[^>]*>")
    private val CONTROL_CHARS_REGEX = Regex("[\\p{Cntrl}\\u202A-\\u202E\\u2066-\\u2069]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    /**
     * Strips full script/style blocks, HTML markup, control/bidi override characters,
     * collapses whitespace, and enforces a sensible length limit on user-entered names.
     */
    fun sanitizeName(raw: String): String {
        return raw
            .replace(SCRIPT_BLOCK_REGEX, "")
            .replace(STYLE_BLOCK_REGEX, "")
            .replace(HTML_TAG_REGEX, "")
            .replace("<", "")
            .replace(">", "")
            .replace(CONTROL_CHARS_REGEX, "")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
            .take(MAX_NAME_LENGTH)
    }
}

object UrlValidator {
    enum class UrlError {
        EMPTY,
        DANGEROUS_SCHEME,
        MISSING_PROTOCOL,
        INVALID
    }

    private val DANGEROUS_SCHEMES = listOf(
        "javascript:",
        "data:",
        "vbscript:",
        "file:",
        "content:",
        "intent:",
        "blob:"
    )

    private val CONTROL_CHARS_REGEX = Regex("[\\p{Cntrl}\\u202A-\\u202E\\u2066-\\u2069]")

    fun validate(raw: String): UrlError? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return UrlError.EMPTY
        if (CONTROL_CHARS_REGEX.containsMatchIn(trimmed)) return UrlError.INVALID

        val lower = trimmed.lowercase()
        if (DANGEROUS_SCHEMES.any { lower.startsWith(it) }) {
            return UrlError.DANGEROUS_SCHEME
        }
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            return UrlError.MISSING_PROTOCOL
        }
        if (trimmed.any { it.isWhitespace() }) {
            return UrlError.INVALID
        }

        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase()
            if (scheme != "http" && scheme != "https") {
                return UrlError.DANGEROUS_SCHEME
            }
            // Reject embedded credentials in user-entered URLs (user:pass@host)
            if (!uri.rawUserInfo.isNullOrEmpty()) {
                return UrlError.INVALID
            }
            val host = uri.host
            val hasValidDots = host != null &&
                !host.startsWith('.') &&
                !host.endsWith('.') &&
                !host.contains("..")
            if (host.isNullOrBlank() || !hasValidDots) {
                UrlError.INVALID
            } else if (host.equals("localhost", ignoreCase = true) || host.contains('.')) {
                null
            } else {
                UrlError.INVALID
            }
        } catch (_: Exception) {
            UrlError.INVALID
        }
    }

    fun isSafeHttpUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return validate(url) == null
    }

    fun extractDisplayDomain(url: String): String {
        val cleaned = url.trim().replace(CONTROL_CHARS_REGEX, "")
        return try {
            val host = URI(cleaned).host
            if (!host.isNullOrBlank()) {
                host.removePrefix("www.")
            } else {
                cleaned.removePrefix("https://").removePrefix("http://").substringBefore("/")
            }
        } catch (_: Exception) {
            cleaned.removePrefix("https://").removePrefix("http://").substringBefore("/")
        }
    }
}
