# 05 — Performance Assessment

**Targets (Engineering Baseline — NOT Claimed Until Measured):**

| Metric | Target | Current Measurement Status |
|---|---|---|
| Cold startup | ≤ 2.5 s | NOT MEASURED (blocked by ~1.42 s forced splash!) |
| Local screen rendering | ≤ 300 ms | NOT MEASURED |
| Typical API response | ≤ 500 ms P95 | NOT MEASURED |
| Local search | ≤ 300 ms | NOT MEASURED |
| Rendering frame rate | 60 FPS base / 90–120 Hz capable | NOT MEASURED |

---

## 1. Identified Bottlenecks (Evidence-Based)

| ID | Severity | Location | Bottleneck | Expected Impact | Fix Strategy |
|---|---|---|---|---|---|
| `PERF-01` | HIGH | `PosAppState.kt:283-324` | `refreshAll()` executes **14 sequential HTTP calls** one after another (`dashboard` → `categories` → `products` → `rate` → `sales` → `movements` → 8 Admin calls). At 100ms RTT over Tailscale, that's **1.4s+ minimum** (and 5–15s on slower mobile links). | Slow login, slow pull-to-refresh, slow post-sale recovery | Parallelize independent calls with `coroutineScope { async { ... } }` (`Dispatchers.IO`). Stage B ✅ |
| `PERF-02` | HIGH | `ManagementSheets.kt:350,446,580,854,1126`, `PurchasesAndReportsSheets.kt:149`, `ShopExpensesSheet.kt:237`, `MoreScreen.kt:640,1003` | Entire lists rendered inside single `LazyColumn { item { Column { list.forEachIndexed { ... } } } }` — **completely disables virtualization**. | Severe jank / frame drops / OOM with 300+ records | Tracked for incremental conversion to `itemsIndexed(..., key = { _, it -> it.id })` (note: glass grouped cards require careful visual preservation; safe quick optimization for unbounded lists). |
| `PERF-03` | HIGH | `CinematicStartupOverlay.kt:57-100` | Mandatory **~1.42 s** blocking splash animation on every cold start even when app is ready and even when `ANIMATOR_DURATION_SCALE = 0`. | Consumes >56% of 2.5s cold startup target; ignores reduced motion | Respect `LocalReducedMotion.current` (instant finish when reduced motion enabled) and allow tap-to-skip while keeping the crisp Apex Prism animation. Stage B ✅ |
| `PERF-04` | HIGH | `ElectricalPOS.Api/Controllers/ExpensesController.cs:94` | `await db.CashTransactions.AsNoTracking().ToListAsync()` loads the **entire** cash ledger into memory to compute summary totals. | Memory growth & slow `/api/expenses/summary` over time | Replace with SQL `SumAsync` / filtered aggregates (Backend dependency — WPF already optimized!). |
| `PERF-05` | MEDIUM | `MainShell.kt:103-112` | Eagerly pre-mounts `Catalog`, `Pos`, and `More` tabs 220–550ms after launch regardless of memory pressure. | Higher startup RAM & frame work on low-end devices | Keep lightweight on low-end devices or defer; document measurement plan. |
| `PERF-06` | MEDIUM | `InvoicePrinter.kt:168-176` | Creates a `WebView(context)` on every print without `destroy()` after job submission; holds Activity reference. | Memory leak (~20–40MB per retained WebView) | Destroy WebView safely on completion/cancel or use applicationContext? (Note: PrintManager requires Activity window token for UI dialog — use `WeakReference` + delayed/safe cleanup after `createPrintDocumentAdapter` starts / activity destroy!). Stage B ✅ |
| `PERF-07` | MEDIUM | `MainActivity.kt:114-137` | `requestHighestRefreshRate()` forces 120/144Hz unconditionally even in Battery Saver mode. | Unnecessary battery drain on static POS screens | Respect `PowerManager.isPowerSaveMode` and fall back to default refresh rate when saving battery. Stage B ✅ |
| `PERF-08` | MEDIUM | `PosApiClient.kt:19-23` | No HTTP connection pool tuning or gzip/cache headers; no retry backoff for transient `GET` drops. | Extra tail latency on Tailscale/cellular links | Configure `OkHttpClient` `ConnectionPool`, timeouts, `retryOnConnectionFailure(true)`, and safe exponential backoff for idempotent `GET`s only. Stage B ✅ |
| `PERF-09` | MEDIUM | `PosAppState.kt:520,556,643,733,755,857,889,915,1253,1275` | Every single small mutation triggers a full 14-request `refreshAll()` instead of targeted refresh. | Excessive server load & SQL Server queries across LAN/Tailscale | Parallelize `refreshAll()` first; selectively refresh only affected slices where safe (e.g., `refreshDashboardAndRate`). Stage B ✅ |
| `PERF-10` | LOW | `Glasmio` Glass layers (`PosGlassWidgets.kt`) | Continuous blur & backdrop sampling increases GPU overdraw on low-end Mali/Adreno GPUs. | Higher GPU usage on budget devices | Already provides `reduceTransparency` & `liquidGlassEnabled` toggles in `AppSettings` — document hardware recommendation. |

## 2. Benchmark & Profiling Plan

1. **Startup:** `adb shell am start -W` (10 cold runs, P50/P95) on Android 12 low-end (3GB RAM) and Android 14+ mid-range (120Hz).
2. **List Scroll:** Seed 1,000 products & 500 customers in demo/staging, run Macrobenchmark `FrameTimingMetric` + `dumpsys gfxinfo`.
3. **API Load:** Measure `/api/dashboard`, `/api/products`, `/api/expenses/summary`, and parallelized `refreshAll()` with 10k invoices and 50k cash rows over Tailscale.
4. **Memory:** Run LeakCanary in debug builds while printing 10 invoices and switching tabs 50 times.
