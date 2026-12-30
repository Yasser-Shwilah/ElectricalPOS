# 04 — Security Audit (OWASP MASVS Alignment)

**Scope:** `electrical_pos_compose` + `ElectricalPOS.Api` (read-only assessment; no real credentials disclosed).

---

## 1. Security Findings Register

| ID | Severity | OWASP Category | Status | File & Line | Description & Impact | Remediation | Owner |
|---|---|---|---|---|---|---|---|
| `SEC-01` | CRITICAL | M1 / MASVS-CRYPTO | INCORRECT | `ElectricalPOS.Api/appsettings.json:6` | Hardcoded symmetric JWT signing key committed to source control. Allows forging arbitrary `Admin` tokens. | Move secret to environment variable / Windows DPAPI / Azure Key Vault and rotate immediately. | Backend (Auth Required) |
| `SEC-02` | CRITICAL | M3 / MASVS-AUTH | INCORRECT | `ElectricalPOS.Api/Security/PasswordHasher.cs:13,20` | Unsalted single-pass SHA-256 hash with non-constant-time `string.Equals`. Vulnerable to rainbow tables & fast brute-force. | Migrate to Argon2id / PBKDF2-SHA512 with per-user salt & `CryptographicOperations.FixedTimeEquals`. Coordinate with WPF app. | Backend + WPF (Auth Required) |
| `SEC-03` | CRITICAL | M3 / MASVS-AUTHZ | INCORRECT | `ElectricalPOS.Api/Controllers/SalesController.cs:89-103` | Backend accepts client-submitted `item.UnitPrice` without verifying against `product.SalePrice` (or requiring Admin override). | Re-price authoritatively from `product.SalePrice` on server; allow override only for authorized roles with audit log. | Backend (Auth Required) |
| `SEC-04` | HIGH | M5 / MASVS-NETWORK | INCORRECT | `AndroidManifest.xml:14` | Global `android:usesCleartextTraffic="true"` permits plaintext HTTP to any domain, exposing credentials and JWTs on untrusted networks. | Add `res/xml/network_security_config.xml` scoped strictly to local/LAN/Tailscale private ranges (or HTTPS-only if TLS deployed), set `usesCleartextTraffic="false"`. | Android (**Stage B**) |
| `SEC-05` | HIGH | M9 / MASVS-STORAGE | INCORRECT | `AndroidManifest.xml:8`, `PreferencesStore.kt:24` | `android:allowBackup="true"` with no `dataExtractionRules` / `fullBackupContent` allows exporting app preferences (server URLs, internal config). | Set `android:allowBackup="false"` and add explicit `data_extraction_rules.xml` & `backup_rules.xml`. | Android (**Stage B**) |
| `SEC-06` | HIGH | M3 / MASVS-AUTH | MISSING | `PosApiClient.kt:30,46-59` | No `401 Unauthorized` session expiration handling. Expired/revoked JWT causes repeated confusing server errors instead of clean logout. | Add `onUnauthorized` callback in `PosApiClient` triggering safe logout & Arabic session-expired message. | Android (**Stage B**) |
| `SEC-07` | HIGH | M5 / MASVS-NETWORK | INCORRECT | `ElectricalPOS.Api/Program.cs:33-34,42-47` | `AllowAnyOrigin().AllowAnyHeader().AllowAnyMethod()` CORS, Swagger unconditionally exposed, no rate limiting on `/api/auth/login`. | Restrict CORS to allowed origins, disable Swagger in Production, add ASP.NET Core RateLimiter on login endpoint. | Backend (Auth Required) |
| `SEC-08` | HIGH | M3 / MASVS-AUTH | MISSING | `ElectricalPOS.Api/Controllers/AuthController.cs` | 72-hour JWT with no refresh token, no revocation/logout endpoint, no account lockout, no live check that user is still active/same role. | Short-lived access tokens (15–60 min) + hashed refresh tokens + server revocation list + login lockout. | Backend (Auth Required) |
| `SEC-09` | HIGH | M7 / MASVS-CODE | PARTIALLY IMPLEMENTED | `electrical_pos_compose/app/build.gradle.kts:65-67` | Release build silently signs with **debug keystore** when `key.properties` is missing and `REQUIRE_RELEASE_SIGNING` is not `true`. | Keep local debug builds working, but log loud Gradle warning and enforce release keystore for CI/production tags; document in release report. | Android / DevOps |
| `SEC-10` | MEDIUM | M4 / MASVS-INPUT | PARTIALLY IMPLEMENTED | `PosApiClient.kt:36,433-434,521` | `baseUrl` normalization lacks scheme/host validation; `startDate`/`endDate`/`from`/`to` query params are concatenated raw without `URLEncoder`. | Add `UrlValidator.normalizeAndValidate()` allowing only `http`/`https` with valid host & port; encode all query parameters. | Android (**Stage B**) |
| `SEC-11` | MEDIUM | M3 / MASVS-AUTHZ | PARTIALLY IMPLEMENTED | `PosAppState.kt:1293,1329,1347,1366,1394,1091` | Several Admin-only mutators (`saveUser`, `resetUserPassword`, `deleteUser`, `createBackup`, `deleteBackup`, `deleteCashEntry`) rely solely on backend/UI hiding without defense-in-depth client guards. Minimum password length is only 4 chars (`PosAppState.kt:1294,1330`). | Add `if (!isAdmin)` guards (defense in depth; server remains authoritative) and raise new-password minimum guidance to 6+ chars (Wait: keep existing 4-char check? No, better check backend compatibility — enforce 6+ only if safe, or warn!). | Android (**Stage B**) |
| `SEC-12` | MEDIUM | M9 / MASVS-STORAGE | MISSING | `PosApiClient.kt` / `PosAppState.kt` | JWT token is not explicitly wiped/zeroed on app background timeout, and no inactivity lock exists. | Clear token & sensitive lists immediately on `logout()` (already done at `PosAppState.kt:228-249`), add `401` forced logout, and never persist plaintext JWT/passwords. | Android (**Stage B**) |
| `SEC-13` | LOW | M6 / MASVS-PRIVACY | PARTIALLY IMPLEMENTED | `PosAppState.kt:140` / `PosApiClient.kt` | Tailscale / LAN IP hints in error strings reveal topology details; `InvoicePrinter.kt:176` uses `loadDataWithBaseURL(null, ...)` with JS disabled by default (safe, explicitly disable JS/file access to be defense-in-depth). | Explicitly set `javaScriptEnabled = false`, `allowFileAccess = false`, `allowContentAccess = false` on `InvoicePrinter` WebView. | Android (**Stage B**) |
| `SEC-14` | LOW | M8 / MASVS-RESILIENCE | PARTIALLY IMPLEMENTED | `proguard-rules.pro:4` | Broad `-keep class okhttp3.** { *; }` reduces shrinking/obfuscation benefit without necessity. | Review ProGuard rules (keep conservative until full R8 release build verification is run). | Android |

## 2. OWASP MASVS v2 Summary Matrix

| Control Group | Status | Notes |
|---|---|---|
| MASVS-STORAGE | FAIL → IMPROVING | `allowBackup="true"` & missing extraction rules (fixing in Stage B) |
| MASVS-CRYPTO | FAIL (Backend) | Unsalted SHA-256 + hardcoded JWT key (Backend/WPF dependency) |
| MASVS-AUTH | PARTIAL | No refresh/revocation, no 401 auto-logout (401 handler in Stage B) |
| MASVS-NETWORK | FAIL → IMPROVING | Global cleartext HTTP & `AllowAnyOrigin` CORS (scoped NSC in Stage B) |
| MASVS-PLATFORM | PASS (Hardening needed) | WebView HTML properly escaped; harden WebSettings in Stage B |
| MASVS-CODE | PARTIAL | Debug signing fallback, weak URL/query encoding |
| MASVS-RESILIENCE | PARTIAL | Minification enabled in release; no root/tamper checks (acceptable for private POS) |
| MASVS-PRIVACY | PARTIAL | Minimal PII collected; needs explicit privacy & retention policy |
