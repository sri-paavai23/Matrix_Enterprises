# TEST BASELINE & QUALITY ASSURANCE AUDIT
**System:** Shree Velammal Pharmacy ERP  
**Baseline Date:** 2026-11-04  

---

## 1. Existing Test Infrastructure

| Test Type | Existing Setup | Current Status | Coverage |
| :--- | :--- | :---: | :--- |
| **Unit Tests** | No automated unit test runner in `package.json` | Missing | 0% automated |
| **Integration Tests** | Ad-hoc TypeScript scripts in `scratch/` | Partial | Manual execution via `node` / `tsx` |
| **End-to-End Tests** | None | Missing | 0% |
| **Typecheck** | `npx tsc --noEmit` | **Passing** | 100% of codebase typechecked clean |
| **Linter** | `npm run lint` (`eslint src`) | **Passing** (34 warnings) | 100% of files parsed |
| **Production Build**| `npm run build` (`next build --webpack`) | **Passing** | 100% of 14 routes compile successfully |

---

## 2. Review of Ad-Hoc Scratch Test Scripts

The repository contains several custom inspection and verification scripts in `scratch/`:

1. `scratch/test-mariadb-adapter.js`: Verifies MariaDB adapter initialization and queries active Financial Years. (Passed).
2. `scratch/check-tables.ts`: Verifies existence of core database tables.
3. `scratch/inspect-sales-items.ts`: Inspects sale invoices, item line quantities, unit prices, and tax rates.
4. `scratch/test-gst-reports.ts`: Validates generation of GSTR-1, GSTR-3B, and rate summaries.
5. `scratch/test-operations-reports.ts`: Validates operational registers (sales, purchases, inventory valuation).
6. `scratch/test-ca-reports.ts`: Validates Trial Balance balance `(Debits == Credits)` and P&L balances.

---

## 3. Recommended Automated Test Suite Architecture

To achieve production certification without altering production data, an automated test runner (e.g. Node.js built-in test runner or Vitest) should be configured with test suites covering:

1. **Accounting Invariants**:
   - `Debits == Credits` on POS cash sales.
   - `Debits == Credits` on UPI / Card sales.
   - `Debits == Credits` on purchase inward entries.
   - `Debits == Credits` on sales returns.
   - Trial Balance equilibrium across all fiscal periods.
2. **Statutory Gating**:
   - Sale of Schedule H1 medicine rejected when Doctor Reg No is absent.
   - Sale of Schedule H1 medicine permitted when Doctor Reg No is provided.
3. **Inventory Integrity**:
   - Stock deduction concurrency: Cannot oversell beyond `currentStock`.
   - Proportional stock restoration on returns.
   - Expiry status calculation (<0 = Expired, <30 = Critical, <90 = Warning).
4. **Fiscal Boundary Protection**:
   - Backdated posting to closed financial years is rejected.
   - Cross-period ledger references are rejected.
5. **GST Math Verification**:
   - Inclusive tax calculation matches: `Tax = Total - (Total / (1 + Rate/100))`.
   - Round-off formula is exact to ₹0.50.

