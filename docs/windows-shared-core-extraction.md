# Shared Core Extraction — First Slice

## Status
- Work is isolated to `desktop/windows-foundation`.
- The Android application now depends on `:shared:core`.
- `:shared:core` is a Kotlin/JVM module targeting JVM 11 and has no Android, Room, Compose, or Android lifecycle dependencies.
- The first extracted production classes are `BalanceSummaryCalculator` and `MoneyFormat`.
- Their package remains `com.example.domain`, so Android call sites do not need source-level API changes.
- Original implementations were moved byte-for-byte in behavior; the module contains parity tests for the existing arithmetic and formatting rules.

## Baseline dependency map

| Source | Current dependencies | Extraction decision |
|---|---|---|
| `BalanceSummaryCalculator.kt` | Kotlin standard library only | Extracted to shared core |
| `MoneyFormat.kt` | Java text/locale APIs and Kotlin math | Extracted to shared core; JVM-compatible |
| `DateUtils.kt` | Java Calendar, Date, SimpleDateFormat, default timezone and current clock | Leave in Android app for now; separate deterministic date rules from clock/UI formatting before extraction |
| `LedgerCalculator.kt` | Room entities `TransactionEntity`, `CreditorDebtEntity`, `MonthRecordEntity`, `ObligationEntity`, `TailoringOrderEntity`; `SandooqiSettings`; DateUtils | Do not move until persistence entities are mapped to pure domain records |
| `BalanceSummaryCalculatorTest.kt` | JUnit 4; currently exercises Android app dependency | Retained as Android-side regression coverage |
| `SandooqiDomainUnitTest.kt` | Room entities, backup classes and several app-domain classes | Retained in app; its MoneyFormat assertions continue to exercise the shared module through the app dependency |

## Ledger extraction boundary

The ledger calculator currently consumes persistence-shaped Room entities directly. The most important record inputs include:
- Transactions: account/type/category, cents, month/date, transfer endpoints, credit-purchase flag and debt link.
- Month records: salaries, explicit carryover, close state, carried-forward balance and merged-account flag.
- Debts and obligations: amount/paid amount, kind, due date, start month, paid/suspended months and pause metadata.
- Tailoring orders: totals, paid/refunded amounts, costs and cancellation/completion state.
- Settings: legacy personal opening balance and sewing opening balance.

The next safe step is to introduce pure immutable domain records and explicit Room-to-domain mapping, then compare the extracted ledger against the current implementation using the existing fixtures. Do not alter ledger formulas while doing this.

## Explicitly deferred
- No change to payment, collection, cancellation or refund workflows.
- No change to Room schema or migrations.
- No change to Android application ID, signing configuration, version, or release branch.
- No Windows UI or desktop database has been added yet.
- No synchronization behavior is implied by this module.

## Validation
The Android build workflow has been configured to include `desktop/windows-foundation`. The extraction is not considered validated until GitHub Actions reports success for both shared-core tests and the Android app unit tests/build.
