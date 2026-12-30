# 02 — Architecture Assessment

**Scope:** `electrical_pos_compose` (Android Kotlin/Compose) & `ElectricalPOS.Api` (ASP.NET Core / EF Core SQL Server)

---

## 1. Current Architecture Diagram

```mermaid
flowchart TD
    subgraph Android["Android App (electrical_pos_compose)"]
        MA["MainActivity.kt<br/>(ComponentActivity, remember PosAppState)"]
        UI["Compose Screens & Sheets<br/>DashboardScreen, CatalogScreen, PosScreen,<br/>MoreScreen, ManagementSheets, ShopExpensesSheet,<br/>PurchasesAndReportsSheets, LoginScreen"]
        COMP["UI Components & Theme<br/>Glasmio 0.1.7, PosGlassWidgets, PosSkeleton,<br/>PosMotion, PosHaptics, InvoicePrinter (WebView)"]
        STATE["PosAppState.kt (1,449 LOC God Object)<br/>State + Business Logic + Demo Mode +<br/>Financial Math + Orchestration"]
        PREF["PreferencesStore.kt<br/>(Plain SharedPreferences)"]
        API_CLI["PosApiClient.kt (714 LOC)<br/>OkHttp 4.12 + manual org.json"]
        MODELS["Models.kt<br/>(Double monetary fields)"]
        MA --> UI
        MA --> STATE
        UI --> COMP
        UI --> STATE
        STATE --> PREF
        STATE --> API_CLI
        STATE --> MODELS
        API_CLI --> MODELS
    end

    subgraph Backend["Companion API (ElectricalPOS.Api)"]
        PROG["Program.cs<br/>JWT Bearer, AllowAnyOrigin CORS, Swagger"]
        CTRL["11 Controllers<br/>Auth, Sales, Purchases, Catalog, Expenses,<br/>Operations, Dashboard, Reports, ExchangeRates,<br/>Users, Backups"]
        DBCTX["PosDbContext.cs (EF Core)"]
        PROG --> CTRL
        CTRL --> DBCTX
    end

    subgraph Desktop["Legacy Windows Ecosystem"]
        WPF["ElectricalPOS (WPF .NET Desktop)"]
        SQL[("SQL Server<br/>ElectricalPOS_DB")]
        WPF --> SQL
    end

    API_CLI -- "HTTP/JSON (LAN or Tailscale 100.x)" --> PROG
    DBCTX --> SQL
```

## 2. Codebase Inventory (Verified)

| Layer | Files | Total Lines | Key Technologies |
|---|---:|---:|---|
| Android `app/src/main/java` | 28 `.kt` | ~13,560 | Kotlin 2.4.21, Compose, AGP 9.4.1, Glasmio 0.1.7, OkHttp 4.12.0, `org.json` |
| Android `app/src/test/java` | 1 `.kt` | 94 | JUnit 4.13.2 (7 tests) |
| Android Config & Resources | 18 | ~1,427 | `minSdk=31`, `targetSdk=36`, `compileSdk=37.1`, Cairo TTF fonts |
| Companion API (`ElectricalPOS.Api`) | 17 `.cs`/`.json` | ~2,639 | ASP.NET Core, EF Core SQL Server, JWT Bearer, SHA-256 hasher |

## 3. Data Flow Analysis

1. **Startup:** `MainActivity.onCreate()` calls `enableEdgeToEdge()`, `requestHighestRefreshRate()`, and creates `PosAppState(applicationContext, scope)` via `remember {}` (`MainActivity.kt:44`). `CinematicStartupOverlay` runs for ~1.42s.
2. **Authentication:** `LoginScreen` calls `state.login()` → `api.login()` (`POST /api/auth/login`) → stores JWT **in memory only** (`PosApiClient.token`) → triggers `refreshAll()`.
3. **Sync (`refreshAll()`):** Sequentially fires **5 core GETs** (plus 1 stock movements GET, plus **8 Admin GETs** = **14 sequential HTTP round-trips**). Responses are parsed via `org.json` into `SnapshotStateList` / `mutableStateOf` properties.
4. **Mutations:** Screens invoke `suspend` functions directly on `PosAppState` (e.g., `completeSale`, `saveProduct`, `createShopExpense`), which call `api.*` and then trigger `refreshAll()` inside the **same `try/catch`**.
5. **Printing:** `InvoicePrinter` builds an escaped HTML string, spins up an unmanaged `WebView(context)`, and invokes Android `PrintManager`.

## 4. Architectural Findings

| ID | Severity | Status | Location | Finding |
|---|---|---|---|---|
| `ARCH-01` | HIGH | INCORRECT | `MainActivity.kt:44`, `PosAppState.kt:29-1449` | Single 1,449-line God Object (`PosAppState`) combines ViewModel, Repository, Domain/Financial rules, Demo mock store, Toast/UI state, and Haptics. Instantiated with `remember {}` instead of a lifecycle-aware `ViewModel`. |
| `ARCH-02` | HIGH | MISSING | `ElectricalPOS.Api` / Android | Zero Dependency Injection (no Hilt/Koin/manual factory container), making unit testing `PosAppState` and swapping `PosApiClient` impossible without Android `Context`. |
| `ARCH-03` | HIGH | MISSING | `electrical_pos_compose/app/build.gradle.kts` | No local persistence / cache layer (Room/SQLite/DataStore). Only `SharedPreferences` exists for theme & URLs. Process death destroys session, cart, and cached catalog. |
| `ARCH-04` | MEDIUM | PARTIALLY IMPLEMENTED | `PosApiClient.kt:17-714` | Manual `org.json` parsing with zero schema contract validation, zero typed error classes (only `PosApiException(message)` — no HTTP status code preserved!), and no `401` interceptor. |
| `ARCH-05` | MEDIUM | INCORRECT | `PosAppState.kt:176-200`, `DemoData.kt` | Demo mode branches (`if (isDemoMode)`) are interleaved inside every production business method instead of isolated behind a `PosRepository` interface. |
| `ARCH-06` | MEDIUM | MISSING | `ElectricalPOS.Api/Program.cs` | No API versioning (`/api/v1/...`), creating breaking-change risk as WPF/API/Android evolve independently. |
| `ARCH-07` | LOW | PARTIALLY IMPLEMENTED | `electrical_pos_compose/app/build.gradle.kts:24` | `minSdk = 31` (Android 12+) excludes Android 10/11 devices that are common in commercial POS deployments. |
| `ARCH-08` | MEDIUM | MISSING | `PosAppState.kt` / `Models.kt` | Inconsistent low-stock thresholds across ecosystem: WPF `StatisticsService.cs:50` (`<= 1`), WPF `ReportsViewModel.cs:116` (`< 10`), API `CatalogController.cs:99` (`<= 5`), Android `Models.kt:29` (`1..4`). |

## 5. Scalability Limitations & Technical Debt

- **Unbounded list payloads:** `GET /api/products`, `/api/customers`, `/api/suppliers` return entire tables without pagination (`CatalogController.cs:80-108`, `OperationsController.cs:22-30`).
- **In-memory API aggregation:** `ExpensesController.GetSummary` (`ExpensesController.cs:94`) loads the entire `CashTransactions` table into RAM before summing.
- **No modularization:** Single `:app` Gradle module with UI, data, domain, and demo code tightly coupled.
- **No repository abstraction:** Prevents offline cache-first reads, unit testing with fakes, or clean multi-branch scaling.

## 6. Recommended Target Architecture (Pragmatic, Low-Overhead)

Without overengineering or adding unnecessary heavy libraries:
1. Extract pure domain/money utilities (`MoneyMath`, `UrlValidator`, `PosLogger`, `IdempotencyKeys`) and typed API errors (`PosApiException` carrying `statusCode` + `errorCode`).
2. Add a thin `ConnectivityObserver` + `PosApiClient` interceptor layer (request ID, idempotency key, 401 session hook, idempotent GET retry).
3. Introduce clean `PosSessionStore` (or Android Keystore-backed helper when authorized/dependency-free `Encrypted` or Keystore AES-GCM cipher over `SharedPreferences`!) — zero new external dependencies needed!
4. Incrementally split `PosAppState` concerns into focused helpers/state holders over time (keeping `PosAppState` as the stable facade so zero screens break).
