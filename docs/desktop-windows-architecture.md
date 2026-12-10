# Windows Desktop Edition — Architecture Plan

## Scope and safety
- This work lives on `desktop/windows-foundation`, based on the official Android branch.
- The official branch and Android release remain unchanged.
- The first milestone is architecture extraction and parity tests, not a production desktop build.
- No financial formulas, cancellation/refund behavior, or stored records are to be changed as part of the extraction.

## Repository findings
- The project is currently a single Android application module (`:app`).
- The Android entry point is `com.example.MainActivity`; the main UI is Jetpack Compose for Android.
- Persistence is Android Room in `data/local/SandooqiDatabase.kt`, schema version 21, with 20 domain/persistence entity types and explicit migrations.
- `SandooqiViewModel` is an Android `AndroidViewModel`, obtains the Room database from an Android `Application`, and coordinates most application flows and mutations.
- Candidate portable calculation code exists in `domain/LedgerCalculator.kt`, `BalanceSummaryCalculator.kt`, `MoneyFormat.kt`, and parts of `DateUtils.kt`.
- The current calculation layer imports Room entity classes, so it is not yet platform-independent.

## Recommended target architecture
1. `:shared:core` — pure Kotlin domain models, money/date rules, ledger calculations, validation, and use-case interfaces. No Android, Room, Compose UI, or Android lifecycle dependencies.
2. `:shared:data-contracts` — repository contracts and import/export DTOs with stable identifiers and timestamps.
3. Android adapter — keep Room schema, migrations, Android backup, photo picker, biometrics, and updater in the existing Android app. Map Room entities to/from shared domain models.
4. Windows adapter — desktop persistence using a desktop-compatible SQLite/JDBC implementation (or a later shared SQLDelight layer after schema parity is proven). Never point the desktop app at Android's private database file directly.
5. `:desktop:windows` — Compose Desktop UI with desktop navigation, wide tables, keyboard workflows, printing/export, and Windows packaging.
6. Sync service — a later, separately tested layer with per-record IDs, change versions, idempotency keys, conflict handling, and encrypted transport. Do not assume cloud sync exists in this first milestone.

## Extraction order
1. Freeze a baseline of existing calculation tests and representative fixtures.
2. Introduce pure domain data classes, separate from Room-annotated entities.
3. Port one calculator at a time and prove output parity against the Android implementation.
4. Move shared validation and formatting only after parity tests pass.
5. Add a desktop persistence adapter and import/export compatibility tests.
6. Build the Windows UI after the core and data boundaries are stable.
7. Design sync only after local desktop data integrity and backup/restore are verified.

## Explicit non-goals for the first milestone
- No edits to the official Android branch.
- No changes to financial formulas or payment/cancellation/refund flows.
- No destructive database migration or automatic replacement of phone data.
- No public release or automatic sync until the user approves the tested design.
