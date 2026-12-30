# 06 — Synchronization and Data Integrity Assessment

**Context:** Android (`electrical_pos_compose`) and Windows WPF (`ElectricalPOS`) share the same SQL Server database (`ElectricalPOS_DB`), with Android connecting via `ElectricalPOS.Api` over LAN or Tailscale.

---

## 1. Current Synchronization Design

- **Single Source of Truth:** SQL Server (`ElectricalPOS_DB`).
- **Transport:** Stateless pull/push REST API over HTTP (no WebSockets, no push notifications, no delta/ETag sync, no local Room/SQLite database).
- **Conflict Control:** **None** on `Products`, `Customers`, `Suppliers`, `Categories`, `Sales`, or `ExchangeRates`. Last-write-wins without version tokens.
- **Offline Behavior:** Zero local cache; zero connectivity listener (`ACCESS_NETWORK_STATE` not declared). Demo mode exists for testing only.

## 2. Failure-Scenario Analysis (All 7 Required Scenarios)

| # | Scenario | Current Protection | Result Today | Risk |
|---|---|---|---|---|
| 1 | Android creates a sale while Windows modifies the same product (price/stock) | None (`ReadCommitted`, no `RowVersion`, no `UPDLOCK`) | Possible overselling (negative stock) or stale unit price accepted | **CRITICAL** |
| 2 | Internet disconnects during invoice submission | Client `writeTimeout=15s`, no `X-Idempotency-Key` | Server may commit or rollback; client shows generic error with **unknown outcome** | **CRITICAL** |
| 3 | App terminates unexpectedly during sync/submit | None (no persistent state / outbox) | Cart & in-flight state lost; user unsure if sale posted | **HIGH** |
| 4 | Same invoice request submitted twice (retry / double tap) | `withSubmissionGuard` covers same-process double tap ONLY; **no server idempotency** | Network retry creates **DUPLICATE invoice & double stock deduction** | **CRITICAL** |
| 5 | Multiple devices modify the same inventory item | None | Lost update (`quantity` overwritten or oversold) | **CRITICAL** |
| 6 | Older sync response arrives after a newer update | None (`refreshAll` has no monotonic sync generation counter) | Older response can overwrite newer in-memory lists | **HIGH** |
| 7 | Transaction succeeds on server, response lost before reaching Android | None — AND `refreshAll()` failure inside `try/catch` also triggers false failure toast! | User retries → **duplicate invoice**; or UI lies saying sale failed! | **CRITICAL** |

## 3. Specific Evidence-Based Findings

| ID | Severity | Status | Location | Finding & Impact |
|---|---|---|---|---|
| `SYNC-01` | CRITICAL | INCORRECT | `SalesController.cs:74,145` | `InvoiceNumber` generated via `db.Sales.CountAsync(s => s.InvoiceNumber.StartsWith(todayPrefix)) + 1` — race condition under concurrency & collides after invoice deletion! No `UPDLOCK`/`RowVersion` on `Products`. |
| `SYNC-02` | CRITICAL | MISSING | `PosApiClient.kt:252-486` | Zero `X-Idempotency-Key` headers sent on financial POSTs (`createSale`, `recordSalePayment`, `createPurchase`, `payPurchaseDebt`, `payCustomerDebt`, `paySupplierDebt`, `addCashTransaction`, `createShopExpense`). |
| `SYNC-03` | HIGH | INCORRECT | `PosAppState.kt:511-529` (+ lines 555, 642, 728, 753, 856, 888, 914, 1243, 1274) | Post-commit `refreshAll()` runs inside the same `try/catch` as the financial mutation. If `api.createSale()` **succeeds** and `refreshAll()` fails on a flaky link, Android shows *"فشل حفظ الفاتورة"*! |
| `SYNC-04` | HIGH | INCORRECT | `PosAppState.kt:85` | `inFlightKeys = mutableSetOf<String>()` is **not thread-safe**, and **13 of 18 mutators** (`deleteInvoice`, `recordSalePayment`, `saveProduct`, `deleteProduct`, `adjustProductStock`, `createPurchase`, `payPurchaseDebt`, `deletePurchase`, `savePartner`, `deletePartner`, `payPartnerDebt`, `saveExchangeRate`, `saveCashEntry`, `createBackup`, `deleteBackup`) lack `withSubmissionGuard`! |
| `SYNC-05` | HIGH | INCORRECT | `PosAppState.kt:295-324` | `refreshAll()` silently ignores failures on 9 endpoints via `runCatching { ... }.getOrNull()` — leaving stale financial data visible with zero staleness indicator! |
| `SYNC-06` | HIGH | INCORRECT | `SalesController.cs:243`, `PosAppState.kt:551,910` | `DeleteSale` & demo `deleteInvoice` / `deletePurchase` match cash rows using substring `.Contains(invoiceNumber)` (`INV-20260101-100` matches `INV-20260101-1001`!). |
| `SYNC-07` | HIGH | MISSING | `SalesController.cs:271-324`, `OperationsController.cs:82-114` | `AddSalePayment` and `PayCustomerDebt` execute without `BeginTransactionAsync()`, risking partial writes if saving `CashTransactions` fails. |
| `SYNC-08` | MEDIUM | MISSING | `PosAppState.kt:271-330` | No monotonic `syncGeneration` guard — overlapping `refreshAll()` calls allow an older HTTP response to overwrite a newer refresh. |
| `SYNC-09` | MEDIUM | INCORRECT | `PosAppState.kt:882,996` | Demo `payPurchaseDebt` & `payPartnerDebt` copy from stale method parameter (`purchase`/`partner`) rather than current list entry `purchases[idx]` / `targetList[idx]`. |
| `SYNC-10` | MEDIUM | MISSING | `AndroidManifest.xml`, `PosAppState.kt` | No `ACCESS_NETWORK_STATE` / `ConnectivityManager` awareness; no explicit `lastSyncedAt` timestamp or stale-data state shown to user. |

## 4. Recommended Safe Architecture (Authoritative Financial Model)

- **Read Operations:** Safe to cache locally (future Room phase) with explicit `lastSyncedAt` & staleness badge.
- **Financial Writes (Sales, Payments, Purchases, Expenses, Stock Adjustments):** **NEVER execute offline optimistically.** Always require authoritative server validation, unique client-generated UUID `X-Idempotency-Key`, atomic server transaction with `RowVersion` / `UPDLOCK`, and clear separation between *commit succeeded* vs *post-commit refresh failed*.
- **Stage B (Android — Authorized):** Send `X-Idempotency-Key` & `X-Request-ID`, use thread-safe `withSubmissionGuard` across **all** mutations, decouple commit from `refreshAll()`, add monotonic `syncGeneration` guard, track `lastSyncedAt` + `partialSyncErrors`, add `ConnectivityObserver`, and fix exact-match & stale-copy bugs.
- **Backend / DB (Authorization Required):** Persist `IdempotencyKeys` table (or unique column), switch `InvoiceNumber` to SQL `SEQUENCE` or atomic counter table, add `rowversion` concurrency token to `Products`/`Customers`/`Suppliers`, wrap all payments in `Serializable`/explicit transactions, and replace `.Contains()` with exact reference matching.
