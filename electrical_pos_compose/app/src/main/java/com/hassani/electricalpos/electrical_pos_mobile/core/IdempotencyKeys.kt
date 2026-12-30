package com.hassani.electricalpos.electrical_pos_mobile.core

import java.net.URI
import java.util.UUID

/**
 * Generates unique UUIDv4 idempotency and request-correlation identifiers so retries
 * never silently look indistinguishable from fresh financial transactions.
 */
object IdempotencyKeys {
    fun newIdempotencyKey(prefix: String = "pos"): String =
        "${prefix.trim().lowercase().ifEmpty { "pos" }}-${UUID.randomUUID()}"

    fun newRequestId(): String = UUID.randomUUID().toString()
}

/**
 * Strict server URL validator permitting only HTTP/HTTPS schemes with valid host & port.
 * Rejects blank URLs, javascript:/file:/ftp: schemes, credentials in URLs, and whitespace.
 */
object UrlValidator {
    fun normalizeAndValidate(raw: String): Result<String> {
        val cleaned = raw.trim().trimEnd('/')
        if (cleaned.isEmpty()) {
            return Result.failure(IllegalArgumentException("عنوان السيرفر فارغ"))
        }
        val uri = runCatching { URI(cleaned) }.getOrElse {
            return Result.failure(IllegalArgumentException("صيغة عنوان السيرفر غير صالحة"))
        }
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") {
            return Result.failure(IllegalArgumentException("يجب أن يبدأ العنوان بـ http:// أو https://"))
        }
        if (uri.rawUserInfo != null) {
            return Result.failure(IllegalArgumentException("لا يُسمح بتضمين بيانات الدخول في عنوان السيرفر"))
        }
        val host = uri.host
        if (host.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("اسم المضيف أو عنوان IP غير صالح"))
        }
        if (uri.port != -1 && uri.port !in 1..65535) {
            return Result.failure(IllegalArgumentException("رقم المنفذ يجب أن يكون بين 1 و 65535"))
        }
        if (uri.rawQuery != null || uri.rawFragment != null) {
            return Result.failure(IllegalArgumentException("عنوان السيرفر لا يجب أن يحتوي على معلمات استعلام"))
        }
        return Result.success(cleaned)
    }

    fun isTailscaleHost(url: String): Boolean {
        val host = runCatching { URI(url.trim()).host?.lowercase() }.getOrNull().orEmpty()
        return host.endsWith(".ts.net") || isTailscaleCgnatIpv4(host)
    }

    fun isTailscaleCgnatIpv4(host: String): Boolean {
        val parts = host.split('.')
        if (parts.size != 4) return false
        val octets = parts.map { it.toIntOrNull() ?: return false }
        if (octets.any { it !in 0..255 }) return false
        return octets[0] == 100 && octets[1] in 64..127
    }
}
