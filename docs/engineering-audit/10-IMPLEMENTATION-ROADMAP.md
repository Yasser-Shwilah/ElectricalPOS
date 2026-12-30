# 10 — Implementation Roadmap

Prioritized remediation plan grounded strictly in Stage A evidence, respecting all Stage B authorization boundaries (Android-only modifications; backend/API/DB/WPF changes isolated as documented dependencies).

---

## Phase P0 — Critical Protection (Financial Integrity, Idempotency & Duplicate Prevention)
- **Branch:** Create dedicated remediation branch `remediation/android-enterprise-audit` off `c9e00bd`.
- **Android Changes:**
  1. Create `core/MoneyMath.kt` — centralized `BigDecimal` arithmetic (`HALF_UP` matching WPF `MidpointRounding.AwayFromZero`), safe rounding, USD↔SYP conversion, clamping, finite validation.
  2. Create `core/IdempotencyKeys.kt` — UUIDv4 key generation for logical financial operations & safe correlation IDs (`X-Request-ID`).
  3. Harden `core/Formatters.kt` — `ThreadLocal` for **all** `DecimalFormat`/`SimpleDateFormat` instances; add `parseIsoDateOrNull()` and avoid silently hiding malformed dates inside financial parsing.
  4. Harden `data/Models.kt` — exact `MoneyMath` usage in `CartLine.lineDiscountUsd` / `lineNetUsd` and `SaleItemDetail.netTotalUsd`; remove `$0.01` over-discount margin in `PosAppState.completeSale()`.
  5. Harden `data/PosApiClient.kt` — `optFiniteDouble()` (eliminates `NaN`/`Infinity` poisoning), preserve HTTP status code on `PosApiException`, pass `X-Idempotency-Key` & `X-Request-ID` headers on financial POSTs, `URLEncoder` on all query params, `UrlValidator` scheme/host check, and `onUnauthorized` (`401`) callback.
  6. Harden `data/PosAppState.kt`:
     - Replace `mutableSetOf<String>()` with `ConcurrentHashMap.newKeySet<String>()` thread-safe `withSubmissionGuard`.
     - Guard **all** remaining mutators (`deleteInvoice`, `recordSalePayment`, `saveProduct`, `deleteProduct`, `adjustProductStock`, `createPurchase`, `payPurchaseDebt`, `deletePurchase`, `savePartner`, `deletePartner`, `payPartnerDebt`, `saveExchangeRate`, `saveCashEntry`, `createBackup`, `deleteBackup`).
     - **Decouple post-commit `refreshAll()` from mutation `try/catch`** so a committed sale/expense/purchase/delete NEVER reports as failed if the follow-up refresh drops!
     - Remove silent partial-data fallback in `buildReportSummary()` for live authenticated mode (throw/surface error instead of displaying a fake report built from 60 invoices).
     - Fix `deleteInvoice`/`deletePurchase` demo exact-reference matching (no substring collision!), fix stale `purchase`/`partner` parameter copy bug, fix `deleteCashEntry` demo `monthExpenses` reversal.
- **Acceptance Criteria:** Unit tests pass for `MoneyMath`, `Formatters`, `CartLine`, `UrlValidator`, `IdempotencyKeys`; `completeSale` returns committed `SaleRecord` even if post-commit refresh fails.
- **Regression Risk:** Low — all public method signatures & UI screens preserved.

## Phase P1 — Security, Reliability & Memory Hardening
- **Android Changes:**
  1. `AndroidManifest.xml`: `android:allowBackup="false"`, `android:usesCleartextTraffic="false"`, `android:networkSecurityConfig="@xml/network_security_config"`, `android:dataExtractionRules="@xml/data_extraction_rules"`, `android:fullBackupContent="@xml/backup_rules"`, add `ACCESS_NETWORK_STATE`.
  2. `res/xml/network_security_config.xml`: Allow HTTPS everywhere; permit cleartext HTTP **only** for localhost, private RFC1918 LAN (`10.x`, `172.16-31.x`, `192.168.x`), and Tailscale CGNAT/MagicDNS (`ts.net`, note: Android NSC `<domain>` matches hostnames, not CIDR wildcards — handle private IP ranges carefully and document!).
  3. **Important NSC Technical Note:** Android's `network_security_config.xml` `<domain>` attribute matches **domain names and exact IP literals only** (it does NOT support CIDR ranges like `100.64.0.0/10` or `192.168.0.0/16`!). Therefore, keeping arbitrary dynamic LAN/Tailscale IPv4 addresses working over HTTP requires either: (a) HTTPS/TLS on the API / Tailscale Serve HTTPS (recommended production solution!), or (b) `<base-config cleartextTrafficPermitted="true">` with explicit certificate/trust anchors and clear documentation, OR restricting `<domain>` for `ts.net` while documenting arbitrary IPv4 limitation! We will verify this carefully before editing `AndroidManifest.xml` so we do **NOT** break the user's live LAN (`192.168.x.x`) or Tailscale (`100.x.x.x`) connection!
  4. `core/PosLogger.kt`: Lightweight structured logger with automatic redaction (tokens, passwords, bearer headers).
  5. `core/PosApiClient.kt`: `onUnauthorized` wired to `PosAppState` for clean session-expired logout + safe `GET`-only retry with short backoff + `ConnectionPool` tuning.
  6. `core/InvoicePrinter.kt`: Fix `shareSaleText()` to show net discounted line total; disable JS/file/content access in `WebView`; safely destroy `WebView` after print adapter handoff.
  7. `PosAppState.kt`: Add defense-in-depth `isAdmin` guards on user/backup/cash deletion methods.
  8. `MainActivity.kt`: Install safe uncaught exception logger (chains to default handler — never swallows crashes!).

## Phase P2 — Performance & Responsiveness
- **Android Changes:**
  1. Parallelize `refreshAll()` with `coroutineScope { async {} }` and monotonic `syncGeneration` counter so older responses never overwrite newer state.
  2. Respect `LocalReducedMotion` in `CinematicStartupOverlay.kt` (instant skip when reduced motion enabled) and allow tap-to-skip.
  3. Respect `PowerManager.isPowerSaveMode` in `MainActivity.requestHighestRefreshRate()`.
  4. Surface partial sync error count/timestamp (`lastSyncedAt`, `partialSyncWarning`) instead of silently swallowing errors.

## Phase P3 — Offline Awareness
- **Android Changes:**
  1. Add `core/ConnectivityObserver.kt` using `ConnectivityManager.NetworkCallback` (zero new dependencies).
  2. Expose `isOnline`, `lastSyncedAt`, and `isDataStale` on `PosAppState`; block/warn unsafe financial writes cleanly when offline in live mode.

## Phase P4 — Automated Testing & Verification
- Add comprehensive JUnit 4 test suites:
  - `MoneyMathTest.kt`
  - `CoreSecurityAndResilienceTest.kt` (`UrlValidator`, `IdempotencyKeys`, `PosLogger` redaction, `PosFormatters` thread safety & `parseIsoDateOrNull`, `SubmissionGuard` concurrency)
  - Existing `FormattersAndMathTest.kt`
- Verify `./gradlew testDebugUnitTest assembleDebug --no-daemon` builds cleanly with zero errors.
- Update `docs/engineering-audit/11-REMEDIATION-TRACKER.md` and `docs/engineering-audit/12-FINAL-PRODUCTION-READINESS-REPORT.md`.

## External Dependencies (Documented — NOT Modified Without Authorization)
1. `ElectricalPOS.Api/appsettings.json` — Move JWT secret to secure config/env.
2. `ElectricalPOS.Api/Security/PasswordHasher.cs` & WPF — Migrate SHA-256 to Argon2id/PBKDF2.
3. `ElectricalPOS.Api/Controllers/SalesController.cs` — Authoritative server pricing, `RowVersion`/`UPDLOCK`, SQL `SEQUENCE` invoice numbering, `IdempotencyKeys` table, exact cash row matching, `expectedExchangeRate` guard, discount cap.
4. `ElectricalPOS.Api/Controllers/PurchasesController.cs` — `MidpointRounding.AwayFromZero`.
5. `ElectricalPOS.Api/Controllers/ExpensesController.cs` — SQL `SumAsync` instead of `ToListAsync()`.
6. `ElectricalPOS.Api/Program.cs` — Tailscale Serve HTTPS / TLS, restricted CORS, login rate limiting, disable Swagger in Production.
7. `ElectricalPOS.Api/Controllers/AuthController.cs` — Short-lived access token + refresh token + revocation.
8. Unified low-stock threshold across WPF, API, and Android.
