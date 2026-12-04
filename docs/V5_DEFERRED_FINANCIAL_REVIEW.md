# V5 deferred financial review

These findings were identified during a read-only review of the V5 financial-operation code. They are intentionally deferred while the product redesign continues. Do not silently change financial calculations while implementing UI work.

## Deferred findings

1. **Account transfers:** validate source/destination account IDs and available source balance before recording a transfer.
2. **Negative balance carryover:** review the `max(0L, runningFamily)` clamp in `LedgerCalculator`; confirm that a negative prior balance is not silently carried as zero. Any correction requires regression tests and careful treatment of existing data.
3. **Manual transactions:** validate transaction type (`in`/`out`), supported account ID, positive amount, and required fields.
4. **Duplicate submissions:** add protection against rapid repeated taps creating duplicate payments, transfers, or manual transactions.
5. **Debt payment linkage:** associate payment transactions with stable debt IDs and audit the historical linkage/migration implications.

## Constraints

- Do not change cancellation/refund formulas before separately reviewing `recordOrderPayment`, `payOrder`, and `collectOrder` and their related cancellation/refund paths.
- Do not delete, rewrite, or silently normalize existing financial records.
- Before each fix, add focused tests for balances, reports, partial payments, refunds, transfers, and month carryover.
- Treat this document as an open review checklist, not as a claim that every finding is a confirmed production defect.
