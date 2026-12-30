# 09 — Risk Register

Probability & Impact scale: **High / Medium / Low**.

| Risk ID | Risk Description | Prob. | Impact | Severity | Affected Components | Mitigation | Priority |
|---|---|---|---|---|---|---|---|
| `RSK-01` | Hardcoded JWT secret in Git allows forging Admin tokens | High | Critical | **CRITICAL** | `ElectricalPOS.Api/appsettings.json:6` | Externalize to env var / secret store & rotate key | P0 (Backend) |
| `RSK-02` | Client-supplied `unitPrice` trusted by `CreateSale` allows price tampering | Med | Critical | **CRITICAL** | `SalesController.cs:89-103` | Enforce server-side `product.SalePrice` lookup | P0 (Backend) |
| `RSK-03` | Duplicate invoice submission / overselling under network drop or concurrent Android+Windows sales | High | Critical | **CRITICAL** | `SalesController.cs:74,145`, `PosApiClient.kt`, `PosAppState.kt` | Client sends `X-Idempotency-Key` + global thread-safe guards (Stage B); Backend adds `IdempotencyKeys`, `RowVersion`/`UPDLOCK`, SQL `SEQUENCE` | P0 |
| `RSK-04` | Unsalted SHA-256 password hashing enables fast offline cracking | Med | Critical | **CRITICAL** | `PasswordHasher.cs:13` (API & WPF) | Migrate to Argon2id/PBKDF2 with salt & fixed-time compare | P0 (Backend/WPF) |
| `RSK-05` | `Double` floating-point math & `optDouble` `NaN` propagation corrupt monetary totals | High | High | **CRITICAL** | `Models.kt`, `PosAppState.kt`, `PosApiClient.kt` | Add `MoneyMath` (`BigDecimal`, `HALF_UP`) + `optFiniteDouble()` + strict validation (Stage B) | P0 |
| `RSK-06` | `refreshAll()` failure after committed sale displays false "Sale Failed" message → cashier retries → duplicate sale | High | Critical | **CRITICAL** | `PosAppState.kt:511-529, 555, 1253` | Decouple mutation commit from post-commit refresh (Stage B) | P0 |
| `RSK-07` | Silent fallback report computed from last 60 invoices misleads management decisions | Med | High | **HIGH** | `PosAppState.kt:1408-1447` | Never fabricate authoritative reports on API failure; return explicit error or label partial demo data (Stage B) | P0 |
| `RSK-08` | Global `usesCleartextTraffic="true"` + `allowBackup="true"` expose credentials/tokens | Med | High | **HIGH** | `AndroidManifest.xml:8,14` | Scope cleartext via `network_security_config.xml` (LAN/Tailscale/localhost) & set `allowBackup="false"` + extraction rules (Stage B) | P1 |
| `RSK-09` | Substring matching `.Contains(invoiceNumber)` deletes unrelated cash ledger entries | Low | High | **HIGH** | `SalesController.cs:243`, `PosAppState.kt:551,910` | Exact-match invoice reference token (Stage B for Android demo; Backend dependency) | P1 |
| `RSK-10` | 14 sequential API calls cause timeouts & poor UX over Tailscale / cellular | High | Medium | **HIGH** | `PosAppState.kt:283-324` | Parallelize independent fetches via `coroutineScope { async {} }` + track `syncGeneration` (Stage B) | P2 |
| `RSK-11` | Non-virtualized `forEachIndexed` lists cause jank/OOM at scale | Med | High | **HIGH** | `ManagementSheets.kt`, `PurchasesAndReportsSheets.kt`, `ShopExpensesSheet.kt`, `MoreScreen.kt` | Incremental migration to `itemsIndexed` with stable keys (follow-up P2) | P2 |
| `RSK-12` | `InvoicePrinter` WebView leak + gross-price share text bug | Med | Medium | **MEDIUM** | `InvoicePrinter.kt:168,189` | Lifecycle-safe WebView cleanup, disable JS/file access, print `netTotalUsd` in share text (Stage B) | P1 |
| `RSK-13` | `CinematicStartupOverlay` adds 1.42s forced cold-start delay & ignores reduced motion | High | Medium | **MEDIUM** | `CinematicStartupOverlay.kt:57-100` | Respect `LocalReducedMotion` + tap-to-skip (Stage B) | P2 |
| `RSK-14` | Zero offline connectivity detection or stale-data warning | High | Medium | **MEDIUM** | `AndroidManifest.xml`, `PosAppState.kt` | Add `ACCESS_NETWORK_STATE`, `ConnectivityObserver`, `lastSyncedAt`, partial error banner (Stage B) | P3 |
| `RSK-15` | Release build silently falls back to debug signing when `key.properties` absent | Med | High | **HIGH** | `app/build.gradle.kts:65-67` | Enforce release keystore in CI (`REQUIRE_RELEASE_SIGNING=true`) & warn loudly in Gradle | P4 |
| `RSK-16` | Non-thread-safe `DecimalFormat`/`SimpleDateFormat` in `PosFormatters` corrupt formatted output | Med | Medium | **MEDIUM** | `Formatters.kt:11-16` | Wrap all formatters in `ThreadLocal` (Stage B) | P1 |
