# 07 — Financial Integrity Assessment (USD / SYP Dual Currency)

**Criticality:** Highest — ElectricalPOS manages commercial revenue, inventory valuation, customer/supplier debts, expenses, and multi-currency USD/SYP accounting.

---

## 1. Cross-Platform Financial Rules Comparison

| Financial Rule | Windows WPF (Authoritative) | Companion API (`ElectricalPOS.Api`) | Android (`electrical_pos_compose`) | Consistent? |
|---|---|---|---|---|
| Monetary data type | `decimal` (`Services/CurrencyService.cs`) | `decimal` (`SalesController.cs`) | **IEEE-754 `Double`** (`Models.kt`, `PosAppState.kt`, `PosApiClient.kt`) | **NO (CRITICAL)** |
| Rounding mode | `MidpointRounding.AwayFromZero` (`CurrencyService.cs:60`) | Mixed: `SalesController.cs` uses `AwayFromZero`; `PurchasesController.cs:63,66,72,77` uses default `ToEven` (banker's rounding)! | Raw `Double` + `kotlin.math.round` (no centralized `BigDecimal.setScale(2, RoundingMode.HALF_UP)`) | **NO (HIGH)** |
| USD precision | 2 decimals (`CurrencyService.cs:59`) | 2 decimals | `DecimalFormat("#,##0.00")` | Partial |
| SYP display precision | `N2` (`CurrencyService.cs:54`) | `N0` in receipt HTML (`SalesController.cs:358`) | `DecimalFormat("#,##0")` (`Formatters.kt:13`) | **Inconsistent display** |
| Exchange rate precision | Rounded to 6 decimals (`ExchangeRateService.cs:55`) | Raw `decimal` | `Double` | Partial |
| Historical invoice rate | Preserved in `ExchangeRateAtSale` / `OriginalSYPTotal` | Preserved on `SaleEntity` & `SaleItemEntity` | Read from API & displayed in `InvoicePrinter` | **YES (Good)** |
| Per-item discount | Subtracted per item; summed on header | Supported (`DiscountAmount`, `OriginalSYPDiscountAmount`) | Supported; **BUG:** `InvoicePrinter.shareSaleText` (`InvoicePrinter.kt:189`) prints gross `item.totalPrice` instead of `item.netTotalUsd`! | **NO (MEDIUM)** |
| Loss / negative-profit sales | Check WPF rule | `Math.Max(0, decimal.Round(finalUsd - totalCostUsd, 2))` (`SalesController.cs:143`) | `max(0.0, ...)` (`PosAppState.kt:425`) — masks real losses as `$0.00` profit! | **Review Needed** |
| Invoice date fallback | Real SQL DateTime | Real SQL DateTime | `PosFormatters.parseIsoDate` (`Formatters.kt:47-55`) **returns `Date()` (today!)** on parse error! | **NO (HIGH)** |
| Low-stock threshold | `<= 1` (`StatisticsService.cs:50`), `< 10` (`ReportsViewModel.cs:116`) | `<= 5` (`CatalogController.cs:99`) | `1..4` (`Models.kt:29`) | **NO (MEDIUM)** |

## 2. Critical Financial Findings

| ID | Severity | Status | Location | Finding & Business Impact |
|---|---|---|---|---|
| `FIN-01` | CRITICAL | INCORRECT | `SalesController.cs:89-103` | Backend trusts client-submitted `item.UnitPrice`. Risk of price tampering or stale-price checkout. (Backend dependency.) |
| `FIN-02` | CRITICAL | INCORRECT | `Models.kt`, `PosAppState.kt`, `PosApiClient.kt` | All Android money math uses `Double`. Classic binary float errors (e.g., `0.1 + 0.2 = 0.30000000000000004`, drift across large SYP totals like `15,000,000.00`) and `JSONObject.optDouble()` returns **`Double.NaN`** on missing/null values — silently corrupting sums! |
| `FIN-03` | HIGH | INCORRECT | `PosAppState.kt:1408-1447` | `buildReportSummary()` silently catches API errors (`runCatching { ... }.getOrNull()`) and **fabricates a financial report** from only the last **60 invoices** (`fetchSales(60)`) and **80 cash entries** (`fetchCashTransactions(80)`) without telling the user it is incomplete! |
| `FIN-04` | HIGH | INCORRECT | `PosApiClient.kt:263` & `SalesController.cs:103` | When issuing SYP invoices, Android converts `unitPriceUsd * rate` (`Double`), sends it, and API divides back `item.UnitPrice / activeRate` rounded to 2 decimals. Round-trip drift plus **no `expectedExchangeRate` guard** if rate changes mid-checkout! |
| `FIN-05` | HIGH | INCORRECT | `PosAppState.kt:401` | Validation allows `discountInCurrency > lineTotalDisplay + 0.01` (permitting a `$0.01` over-discount in USD). |
| `FIN-06` | HIGH | INCORRECT | `Formatters.kt:47-55` | `parseIsoDate()` returns `Date()` (current timestamp!) on blank/malformed ISO strings — silently shifting historical invoice dates to "today" in lists and reports! |
| `FIN-07` | HIGH | INCORRECT | `Formatters.kt:11-16` | `usdFmt`, `usdCompactFmt`, `sypFmt`, `percentFmt`, `dateTimeFmt`, `dateOnlyFmt` are shared non-thread-safe `DecimalFormat`/`SimpleDateFormat` singletons — concurrent calls from `Dispatchers.IO` and UI thread can corrupt formatted currency/date strings! |
| `FIN-08` | MEDIUM | INCORRECT | `InvoicePrinter.kt:189` | `shareSaleText()` shares gross `item.totalPrice` instead of `item.netTotalUsd` when per-item discounts exist, confusing customers comparing shared text vs printed receipt! |
| `FIN-09` | MEDIUM | INCORRECT | `PurchasesController.cs:63-77` | Uses default `MidpointRounding.ToEven` instead of `MidpointRounding.AwayFromZero` used in `CurrencyService.cs` and `SalesController.cs`. (Backend dependency.) |
| `FIN-10` | MEDIUM | INCORRECT | `SalesController.cs:135-142` | Header-level `request.Discount` is not capped against `subtotalUsd` explicitly (only `finalUsd = Math.Max(0, ...)`), allowing recorded `Discount` field to exceed invoice subtotal! (Backend dependency.) |
| `FIN-11` | MEDIUM | PARTIALLY IMPLEMENTED | `SalesController.cs:143`, `PosAppState.kt:425` | Clamping profit to `>= 0` conceals below-cost/loss sales from profit reports. Recommend documenting business confirmation with owner before changing historical behavior. |
| `FIN-12` | LOW | INCORRECT | `PosAppState.kt:1091-1106` | Demo `deleteCashEntry` does not reverse `dashboard.monthExpenses` when deleting an expense. |

## 3. Historical Exchange Rate Preservation

- **Verified GOOD:** Both `SalesController.cs:160-161` and `InvoicePrinter.kt:26-47` preserve and prioritize `exchangeRateAtSale`, `originalSypUnitPrice`, `originalSypTotalPrice`, `originalSypDiscountAmount`, and `originalSypTotal`. Changing the current active exchange rate does **NOT** alter historical invoices.
- **Residual Risk:** If a historical invoice is viewed with `exchangeRateAtSale == null`, Android falls back to `activeRate` (`InvoicePrinter.kt:26`). Add clear label or keep documented.
