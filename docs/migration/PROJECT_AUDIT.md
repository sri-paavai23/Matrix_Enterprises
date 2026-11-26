# PROJECT DISCOVERY & BASELINE AUDIT
**System:** Shree Velammal Pharmacy ERP  
**Audit Date:** 2026-11-04  
**Audit Scope:** Full Application Baseline, Stack Discovery, Infrastructure, Database, Modules, and Security Baseline  
**Auditor:** Senior Software Architect & Pharmacy Systems Principal Engineer  

---

## 1. Executive Summary

Shree Velammal Pharmacy ERP is an enterprise pharmacy retail management, clinical compliance, and financial accounting application tailored for licensed pharmacy operations in Tamil Nadu, India. The system bridges retail point-of-sale (POS) operations with Indian statutory regulations (Schedule H1 prescription tracking, DPDP Act 2023 data masking), Goods & Services Tax (GST) e-filing/reconciliation papers, and double-entry accounting governed by Institute of Chartered Accountants of India (ICAI) principles.

A baseline audit was performed on the existing codebase at `d:\inventory`.

---

## 2. Infrastructure & Runtime Configuration Audit

| Component | Documented / Assumed | Actual Runtime Discovery | Status / Notes |
| :--- | :--- | :--- | :--- |
| **Node.js Runtime** | Node 20+ | Node.js v22.14.0 (Windows x64) | Fully Compatible |
| **Framework** | Next.js 16 | Next.js 16.2.5 (App Router with Webpack) | Active |
| **UI Engine** | React 19 | React 19.2.6 & React DOM 19.2.6 | Active |
| **Language** | TypeScript | TypeScript 6.0.3 | Strict Mode Enabled |
| **Database Engine** | PostgreSQL (in `.env`) | **MariaDB 12.3** (`localhost:3306`, `pharmacy_db`) | **Critical Discovery**: Active database service is MariaDB; PostgreSQL was not installed. Schema & driver adapted to `@prisma/adapter-mariadb`. |
| **ORM Client** | Prisma 7.8.0 | Prisma 7.8.0 with `@prisma/adapter-mariadb` & `mariadb` pool | Fixed & Verified |
| **Build State** | Failing initially | **Passing** (`next build` succeeds across all 14 routes) | Repaired (`react-is` installed, DB driver initialized) |

---

## 3. Database Architecture & Table Inventory

The live MariaDB database `pharmacy_db` contains **21 relational tables** with active foreign keys and indices:

1. **`businesssettings`**: Stores single-row pharmacy credentials (DL numbers 20B/21B, GSTIN, owner details).
2. **`financialyear`**: Fiscal periods with boundary dates (`startDate`, `endDate`), activation flag, and closing lock (`isClosed`).
3. **`product`**: Medicine catalog holding generic name, brand, manufacturer, HSN code, tax rate (default 12%), pack size, and Schedule H1 prescription flag.
4. **`batch`**: Inventory batches linked to products with batch numbers, expiry dates, purchase prices, MRP, selling prices, rack locations, and current stock.
5. **`customer`**: Patient registry with phone numbers, addresses, GSTIN, and senior citizen program enrollment.
6. **`doctor`**: Prescribing physicians with medical council registration numbers (statutorily required for Schedule H1).
7. **`vendor`**: Wholesale pharmaceutical distributors with GSTIN, contact details, and linked ledger accounts.
8. **`sale`**: Retail invoice headers tracking total invoice value, calculated tax, profit margin, payment mode (Cash, UPI, Card), round-off, and source.
9. **`saleitem`**: Invoice line items linked to specific batches, capturing dispensing quantity, unit price, and unit purchase cost.
10. **`salesreturn`**: Credit note returns tracking refunded amounts, original sales invoices, reasons, and return dates.
11. **`purchase`**: Inward stock bills from distributors with invoice numbers, dates, statuses, and total amounts.
12. **`purchaseitem`**: Inward line items linked to batches with quantity received and purchase cost.
13. **`stockadjustment`**: Physical inventory correction ledger tracking damage, expiry write-offs, and stock count variances.
14. **`accountgroup`**: Chart of Accounts parent groupings classified by nature (Asset, Liability, Equity, Income, Expense).
15. **`ledger`**: Sub-ledgers specific to each financial year tracking opening balance, Dr/Cr nature, and current balance.
16. **`journalentry`**: Double-entry financial vouchers (`VOC/SAL/`, `VOC/PUR/`, `VOC/RTN/`, `VOC/JRN/`).
17. **`journalline`**: Voucher debit and credit legs with relational links to ledgers.
18. **`subscription`**: Senior citizen recurring prescription refill plans.
19. **`gstreturnperiod`**: Monthly and quarterly GST filing tracking (GSTR-1, GSTR-3B) with government ARN numbers.
20. **`reconciliationrun`**: Automated GSTR-2B purchase portal matching runs with SHA-256 hash duplication protection.
21. **`reconciliationitem`**: Individual line item reconciliation records with matching status and resolution flags.
22. **`compliancereportexport`**: Audit logs of exported CA compliance reports.

---

## 4. Module Baseline & Operational Health

| Module | Route | Health | Critical Observations |
| :--- | :--- | :---: | :--- |
| **Dashboard** | `/dashboard` | Healthy | Real-time sales aggregation, low stock counts, 90-day expiry warning, Recharts analytics. |
| **POS** | `/pos` | Operational | Prescription billing, Schedule H1 doctor check, inclusive tax calculation, thermal print trigger. |
| **Counter Sale** | `/counter-sale` | Operational | Fast-track OTC keyboard billing, search by name/batch/HSN, walk-in cash defaults. |
| **Inventory** | `/inventory` | Operational | Batch stock level tracking, expiry color-coded badges, manual stock adjustments. |
| **Purchases** | `/purchases` | Operational | Vendor inward stock invoice entry, product master creation on the fly, automated batch increment. |
| **History** | `/history` | Operational | Sales invoice query, detailed item inspection, reprint modal, sale editing with stock rollback. |
| **Returns** | `/returns` | Operational | Refund processing against original sale, refund ceiling check, proportional stock restoration. |
| **Senior Care** | `/senior-care` | Operational | Subscription pipeline (`Pending` ➔ `Dispatched` ➔ `Delivered`), FIFO batch invoice generation. |
| **Ledger Masters** | `/accounting/masters` | Operational | Chart of Accounts hierarchy, ledger creation per financial year, Dr/Cr opening balances. |
| **CA & Compliance** | `/reports/ca-compliance`| Operational | 5 comprehensive sub-suites: Accounts, GST Reports, GSTR-2B Reconciliation, Operations, Schedule H1. |
| **Reports** | `/reports` | Operational | Sales vs profit analytics, H1 transaction list, daybook, trial balance export. |
| **Settings / Mastery**| `/settings` | Operational | Drug licenses, user switching, FY activation, year-end closing wizard, emergency FY reopen. |
| **Authentication** | `/login` | **Defective** | PIN login action was stubbed out as no-op; default user fallback bypassed auth. |

---

## 5. Key Deficiencies Identified During Discovery

1. **Authentication Stub**: `src/app/login/actions.ts` had a placeholder returning `{ success: true, role: "ADMIN" }` without checking user PINs or setting signed session cookies.
2. **Fallback to Admin**: `src/lib/permissions.ts` defaulted to `ADMIN` whenever cookies were absent, enabling unauthenticated administrative access.
3. **Database Driver Mismatch**: `.env` and `schema.prisma` were set to `postgresql`, but the underlying server host was running `MariaDB 12.3` on port 3306.
4. **Missing Dependency**: `react-is` was missing from `node_modules`, causing initial webpack build failure. (Resolved).
5. **Lack of Centralized Validation**: Server actions performed inline checks rather than using standardized schema validators (Zod).
6. **Absence of Route Protection Middleware**: No `middleware.ts` existed to guard `/pos`, `/settings`, and `/reports` against unauthenticated navigation.

---

## 6. Audit Conclusion & Baseline Sign-Off

The core domain architecture and business rules in the codebase are remarkably complete, sophisticated, and tailored to Indian statutory requirements. With the MariaDB driver adapter in place and build errors eliminated, the project is ready for Phase 1 architectural restructuring and security hardening.

