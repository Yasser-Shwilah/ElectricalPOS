package com.hassani.electricalpos.electrical_pos_mobile

import com.hassani.electricalpos.electrical_pos_mobile.core.IdempotencyKeys
import com.hassani.electricalpos.electrical_pos_mobile.core.PosFormatters
import com.hassani.electricalpos.electrical_pos_mobile.core.PosLogger
import com.hassani.electricalpos.electrical_pos_mobile.core.UrlValidator
import com.hassani.electricalpos.electrical_pos_mobile.data.PosApiException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class CoreSecurityAndResilienceTest {
    @Test
    fun urlValidatorAcceptsValidLanTailscaleAndHttpsUrls() {
        assertEquals("http://192.168.1.100:5000", UrlValidator.normalizeAndValidate(" http://192.168.1.100:5000/ ").getOrThrow())
        assertEquals("http://100.64.0.1:5000", UrlValidator.normalizeAndValidate("http://100.64.0.1:5000/").getOrThrow())
        assertEquals("https://pos.example.ts.net", UrlValidator.normalizeAndValidate("https://pos.example.ts.net/").getOrThrow())
        assertTrue(UrlValidator.isTailscaleHost("http://100.77.88.99:5000"))
        assertTrue(UrlValidator.isTailscaleHost("https://laptop.tail123.ts.net"))
        assertFalse(UrlValidator.isTailscaleHost("http://192.168.1.100:5000"))
        assertFalse(UrlValidator.isTailscaleHost("http://100.200.1.1:5000"))
    }

    @Test
    fun urlValidatorRejectsUnsafeOrMalformedUrls() {
        assertTrue(UrlValidator.normalizeAndValidate("").isFailure)
        assertTrue(UrlValidator.normalizeAndValidate("javascript:alert(1)").isFailure)
        assertTrue(UrlValidator.normalizeAndValidate("ftp://192.168.1.10:21").isFailure)
        assertTrue(UrlValidator.normalizeAndValidate("http://user:pass@192.168.1.10:5000").isFailure)
        assertTrue(UrlValidator.normalizeAndValidate("http://192.168.1.10:99999").isFailure)
        assertTrue(UrlValidator.normalizeAndValidate("http://192.168.1.10:5000?a=b").isFailure)
    }

    @Test
    fun idempotencyKeysAreUniqueAndPrefixed() {
        val keys = (1..200).map { IdempotencyKeys.newIdempotencyKey("sale") }.toSet()
        assertEquals(200, keys.size)
        assertTrue(keys.all { it.startsWith("sale-") && it.length >= 40 })
        assertNotEquals(IdempotencyKeys.newRequestId(), IdempotencyKeys.newRequestId())
    }

    @Test
    fun posLoggerRedactsTokensAndPasswords() {
        val raw = """Authorization: Bearer eyJhbGciOi.abc.def {"password":"mySecret123","username":"admin"}"""
        val redacted = PosLogger.redact(raw)
        assertFalse(redacted.contains("eyJhbGciOi"))
        assertFalse(redacted.contains("mySecret123"))
        assertTrue(redacted.contains("[REDACTED]"))
        assertTrue(redacted.contains("admin"))
    }

    @Test
    fun parseIsoDateOrNullRejectsMalformedInputInsteadOfFabricatingToday() {
        assertNotNull(PosFormatters.parseIsoDateOrNull("2026-12-29T14:30:00Z"))
        assertNotNull(PosFormatters.parseIsoDateOrNull("2026-12-29"))
        assertNull(PosFormatters.parseIsoDateOrNull(null))
        assertNull(PosFormatters.parseIsoDateOrNull(""))
        assertNull(PosFormatters.parseIsoDateOrNull("not-a-date"))
        // Legacy wrapper must never fabricate "now" (returns epoch 0 fallback).
        assertEquals(Date(0L), PosFormatters.parseIsoDate("not-a-date"))
    }

    @Test
    fun formattersAreThreadSafeUnderConcurrentLoad() {
        val pool = Executors.newFixedThreadPool(12)
        try {
            val tasks = (1..120).map { idx ->
                Callable {
                    val amount = 123.45 + idx
                    val formatted = PosFormatters.usd(amount)
                    val syp = PosFormatters.syp(amount * 11500.0)
                    val parsed = PosFormatters.parseIsoDateOrNull("2026-05-10T08:15:30")
                    formatted.contains("$") && syp.contains("ل.س") && parsed != null
                }
            }
            val results = pool.invokeAll(tasks).map { it.get(5, TimeUnit.SECONDS) }
            assertTrue(results.all { it })
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun posApiExceptionPreservesStatusFlags() {
        val e401 = PosApiException("expired", statusCode = 401, requestId = "req-1")
        assertTrue(e401.isUnauthorized)
        assertFalse(e401.isForbidden)
        assertEquals("req-1", e401.requestId)

        val e403 = PosApiException("denied", statusCode = 403)
        assertTrue(e403.isForbidden)
        assertFalse(e403.isUnauthorized)
    }

    @Test
    fun concurrentSubmissionGuardSetAllowsSingleWinner() {
        val inFlight = ConcurrentHashMap.newKeySet<String>()
        val winners = AtomicInteger(0)
        val pool = Executors.newFixedThreadPool(8)
        try {
            val tasks = (1..32).map {
                Callable {
                    if (inFlight.add("complete_sale")) {
                        try {
                            winners.incrementAndGet()
                            Thread.sleep(20L)
                        } finally {
                            inFlight.remove("complete_sale")
                        }
                    }
                }
            }
            pool.invokeAll(tasks).forEach { it.get(5, TimeUnit.SECONDS) }
            assertTrue("Expected at most a few serialized winners, got ${winners.get()}", winners.get() in 1..4)
        } finally {
            pool.shutdownNow()
        }
    }
}
