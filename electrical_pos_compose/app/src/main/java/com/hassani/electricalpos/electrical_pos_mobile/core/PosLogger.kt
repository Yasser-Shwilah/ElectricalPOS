package com.hassani.electricalpos.electrical_pos_mobile.core

import android.util.Log

/**
 * Lightweight structured logger with automatic redaction of credentials, tokens,
 * passwords, and Authorization headers. Safe to run in production builds.
 */
object PosLogger {
    private const val TAG = "ElectricalPOS"

    private val bearerRegex = Regex("(?i)(bearer\\s+)[A-Za-z0-9._~+/=-]+")
    private val secretKeyRegex = Regex(
        """(?i)("?(?:password|newPassword|token|accessToken|refreshToken|authorization|secret|apiKey)"?\s*[:=]\s*"?)([^"\s,}]+)""",
    )

    fun redact(raw: String?): String {
        if (raw.isNullOrEmpty()) return ""
        return raw
            .replace(bearerRegex, "$1[REDACTED]")
            .replace(secretKeyRegex, "$1[REDACTED]")
    }

    fun info(component: String, message: String) {
        safeLog(Log.INFO, "[$component] ${redact(message)}", null)
    }

    fun warn(component: String, message: String, error: Throwable? = null) {
        safeLog(Log.WARN, "[$component] ${redact(message)}", error)
    }

    fun error(component: String, message: String, error: Throwable? = null) {
        safeLog(Log.ERROR, "[$component] ${redact(message)}", error)
    }

    private fun safeLog(level: Int, message: String, error: Throwable?) {
        // Guard against android.util.Log "not mocked" exceptions in pure JVM unit tests.
        runCatching {
            when (level) {
                Log.ERROR -> if (error != null) Log.e(TAG, message, error) else Log.e(TAG, message)
                Log.WARN -> if (error != null) Log.w(TAG, message, error) else Log.w(TAG, message)
                else -> Log.i(TAG, message)
            }
        }
    }
}
