# 08 — Testing Strategy

**Baseline Coverage:** 1 test file (`FormattersAndMathTest.kt`), 7 JUnit 4 unit tests, 0 integration tests, 0 UI/instrumented tests, 0 API tests.  
**Target:** ≥ 80% unit test coverage on financial calculation, parsing, validation, and core resilience utilities.

---

## 1. Test Pyramid for ElectricalPOS Android

| Layer | Scope | Tooling | Current | Target |
|---|---|---|---|---|
| **Unit Tests** (`src/test`) | `MoneyMath`, `PosFormatters` (incl. concurrency!), `CartLine`, `UrlValidator`, `IdempotencyKeys`, `PosApiClient` safe JSON helpers, submission guards, error typing | JUnit 4 (already installed — zero new deps!) | 7 tests | **40+ tests** (Stage B) |
| **API Integration Tests** | Auth, RBAC, `CreateSale` pricing/concurrency, idempotency replay, SYP rounding, `DeleteSale` exact match | xUnit + Testcontainers SQL Server or WebApplicationFactory | 0 | Critical endpoints |
| **Compose UI / Instrumented Tests** | Login validation, RTL layout, Cart/Discount/Checkout flow, Skeleton → Error → Retry, Reduced Motion, Keyboard & IME | Compose Testing (`createComposeRule`) | 0 | Smoke flows |
| **Security Tests** | Cleartext blocked on public hosts, backup exclusion, 401 forced logout, Admin-only guards, HTML escaping in `InvoicePrinter` | Automated + manual OWASP ZAP/MobSF | 0 | Every release tag |
| **Performance & Stress Tests** | Cold start, 1,000-product scroll, 14-request parallel sync latency, 10x rapid print memory test | Macrobenchmark + LeakCanary | 0 | Pre-release |
| **Synchronization Tests** | Double-tap submit, lost TCP response + retry, concurrent Android+Windows stock decrement, overlapping refresh | MockWebServer + staging SQL Server | 0 | Before GO decision |
| **Device Compatibility Matrix** | Android 12 (3GB RAM, 60Hz), Android 13/14 (6GB RAM, 90Hz), Android 15/16 (8GB+ RAM, 120Hz), notch/cutout, 3-button & gesture nav, TalkBack, font scale 1.3x | Physical / Emulator matrix | Partial | Before GO decision |

## 2. Critical Golden Financial Test Cases (Mandatory)

1. `MoneyMath.roundUsd` uses `HALF_UP` (matching WPF `MidpointRounding.AwayFromZero`): `1.005 -> 1.01`, `2.345 -> 2.35`, `10.125 -> 10.13`.
2. `0.1 + 0.2 == 0.30` (exact `BigDecimal` addition with zero binary float drift).
3. USD → SYP → USD conversion at realistic Syrian exchange rates (`11,500`, `14,750`, `15,000`) with zero negative values or `NaN`/`Infinity`.
4. Per-item discount clamping strictly at `lineTotal` (zero `$0.01` overshoot!).
5. `PosFormatters` thread-safety under 16 concurrent threads formatting USD, SYP, and dates.
6. `PosFormatters.parseIsoDateOrNull()` returns `null` for malformed dates instead of silently fabricating `Date()`.
7. `UrlValidator` rejects `javascript:`, `ftp:`, blank, or malformed URLs while accepting LAN (`http://192.168.1.100:5000`), Tailscale (`http://100.64.0.1:5000`, `http://pos.tail123.ts.net:5000`), and HTTPS origins.
8. `IdempotencyKeys` produces unique UUIDv4 keys and preserves the same key across retries of one logical checkout attempt.
9. `SubmissionGuard` prevents concurrent duplicate execution across threads (`ConcurrentHashMap.newKeySet()`).
