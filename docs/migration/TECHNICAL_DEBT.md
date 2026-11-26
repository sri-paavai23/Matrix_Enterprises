# TECHNICAL DEBT & CODE QUALITY ASSESSMENT
**System:** Shree Velammal Pharmacy ERP  
**Assessment Date:** 2026-11-04  
**Scope:** Architectural Defects, Duplicate Logic, Outdated Patterns, and Maintenance Risks  

---

## 1. High-Priority Technical Debt

### 1.1 Inconsistent Database Provider & Adapter Configuration
- **Issue**: `.env` previously declared `postgresql://`, while the live server runs `MariaDB 12.3` on port 3306. In addition, Prisma 7 requires driver adapters when initialized in certain runtime modes.
- **Remediation**:
  - Standardize `prisma/schema.prisma` to `provider = "mysql"`.
  - Use `@prisma/adapter-mariadb` with connection pooling in `src/lib/db.ts`.
  - Maintain `.env` with a normalized `mysql://` or `mariadb://` connection string.

### 1.2 Authentication Stub & Missing Route Guarding
- **Issue**: `src/app/login/actions.ts` had a placeholder returning `{ success: true, role: "ADMIN" }` without database verification or password hashing. Furthermore, `getCurrentUser()` fell back to `ADMIN` by default, allowing anyone to bypass authentication.
- **Remediation**:
  - Implement real PIN/password hashing using secure cryptographic functions (`crypto.scrypt` or `bcryptjs`).
  - Eliminate the default `ADMIN` fallback in `getCurrentUser()`.
  - Implement Next.js `middleware.ts` to redirect unauthenticated requests to `/login`.

### 1.3 Missing Centralized Input Validation (Zod)
- **Issue**: Server actions in `pos/actions.ts`, `inventory/actions.ts`, `returns/actions.ts`, and `accounting/actions.ts` manually inspect fields with disparate `if (!data.x) throw new Error(...)` checks rather than validating against structured Zod schemas.
- **Remediation**:
  - Implement `src/lib/validation.ts` defining strict Zod schemas for all client-to-server action inputs (`SalePayloadSchema`, `PurchasePayloadSchema`, `VoucherPayloadSchema`, etc.).
  - Validate all payloads at the entry point of each server action.

---

## 2. Duplicate Business Logic

### 2.1 Sale Processing Duplication
- **Observation**: Both `/pos` and `/counter-sale` share identical core billing logic (stock deduction, pricing, tax calculations, journal creation). Currently, `CounterSaleClient` calls `processSale` from `pos/actions.ts`, which is good, but pricing and tax calculations are partially mirrored on both client components (`subtotal`, `totalTax`, `roundOff`).
- **Remediation**:
  - Consolidate tax and round-off calculation formulas into a pure domain utility function (`src/lib/accounting-utils.ts` or `src/lib/tax-calculator.ts`) so frontend preview and backend execution use the exact same formulas.

### 2.2 Financial Year Boundary Checking
- **Observation**: Multiple server actions (`pos/actions.ts`, `inventory/actions.ts`, `accounting/actions.ts`) independently query `financialyear` to verify that `!fy.isClosed` and that the transaction date is within `startDate` and `endDate`.
- **Remediation**:
  - Leverage `validateTransactionFinancialYear()` from `src/app/accounting/year-end-actions.ts` as the single canonical validator across all server actions.

### 2.3 Auto-Healing Ledger Generation
- **Observation**: Both `pos/actions.ts` and `inventory/actions.ts` define local helper functions `getOrCreateLedger` to look up or lazily create ledger accounts.
- **Remediation**:
  - Extract `getOrCreateLedger()` into a shared accounting service module (`src/lib/services/accounting-service.ts`).

---

## 3. Package & Dependency Hygiene

| Package | Status | Observation | Action |
| :--- | :---: | :--- | :--- |
| `react-is` | **Missing** | Required by `recharts` / `@radix-ui`. Caused build failure initially. | **Installed & Resolved**. |
| `@prisma/adapter-pg` & `pg` | **Redundant** | Installed when attempting PostgreSQL; host uses MariaDB. | Safe to deprecate once MariaDB adapter is verified. |
| `@prisma/adapter-mariadb` & `mariadb`| **Active** | Production-ready MariaDB connector for Prisma 7. | Maintained in `package.json`. |
| `eslint` | Warning | ESLint 10.3 with Next.js plugin peer warnings. | Handled via `--legacy-peer-deps` or pin to ESLint 9 LTS. |

---

## 4. Code Quality & Lint Warnings

The ESLint check reported 34 warnings across client components, primarily due to `Unused eslint-disable directive` from earlier debugging cycles.
- **Remediation**: Remove unused `eslint-disable` comments across `CaComplianceClient.tsx`, `HistoryClient.tsx`, and `InventoryClient.tsx`.

