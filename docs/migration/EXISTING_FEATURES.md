# MATRIX AI PHARMACY ERP – EXISTING FEATURES INVENTORY
## Complete Audit of Existing Next.js / TypeScript Application

### 1. APPLICATION METRICS & STRUCTURE OVERVIEW
- **Repository Path:** `d:\inventory`
- **Current Runtime Stack:** Next.js 16.2.5, React 19, TypeScript, Tailwind CSS, MariaDB 12+ (local port 3306), Prisma ORM 7.
- **Total Frontend Routes:** 16 application routes.
- **Total Database Tables:** 24 relational tables.
- **Current Active Database:** MariaDB (`pharmacy_db`), user `root`.

---

### 2. MODULE-BY-MODULE FEATURE INVENTORY

#### Module 1: Authentication & Session Governance
- **Source Files:** `src/app/login/*`, `src/lib/auth.ts`, `src/lib/permissions.ts`, `src/middleware.ts`
- **Features Implemented:**
  - 4-digit staff PIN authentication.
  - Salted `scrypt` cryptographic PIN hashing (`scrypt$<salt>$<hash>`) with timing-safe comparison.
  - Automatic upgrade of legacy plaintext PINs upon first successful verification.
  - Tamper-proof session tokens signed using `HMAC-SHA256`.
  - Sliding-window brute force rate limiter (locks station after 5 failed attempts within 15 minutes).
  - Role-Based Access Control (RBAC) with 4 strictly defined roles: `ADMIN`, `CASHIER`, `ACCOUNTANT`, `REVIEWER`.
  - Permission enforcement at both middleware and Server Action execution layers.
  - Active staff session switcher in header.
- **Database Tables Touched:** `user`, `auditlog`.

#### Module 2: Dashboard & Executive Analytics
- **Source Files:** `src/app/dashboard/*`, `src/app/page.tsx`
- **Features Implemented:**
  - Executive KPI summary cards: Total Today Sales, Total Invoices, Estimated Profit, Total Active Medicines, Near-Expiry & Low-Stock Alerts.
  - Visual sales trend charts (Recharts) aggregating historical revenue by date.
  - Fast-action buttons to jump directly to POS, Counter Sale, Inward Stock, or Schedule H1 register.
  - Active Financial Year indicator.
- **Database Tables Touched:** `sale`, `product`, `batch`, `financialyear`.

#### Module 3: Point of Sale (POS) Billing
- **Source Files:** `src/app/pos/*`, `src/app/pos/actions.ts`
- **Features Implemented:**
  - High-speed product search across Name, Brand, Manufacturer, HSN, and Batch Number.
  - Pack-size conversion and unit price calculation (`mrp * (qty / packSize)`).
  - Statutory Schedule H1 detection: triggers mandatory prescribing doctor selection and Medical Council Registration Number validation.
  - Patient management: selection of existing patients or on-the-fly registration.
  - Bill-level discounts and automated integer round-off.
  - Payment modes: Cash, UPI (with QR generation display), and Card.
  - Concurrency-safe atomic stock deduction: uses conditional update `WHERE currentStock >= requestedQty` preventing concurrent overselling and negative inventory.
  - Statutory expiry guard: strictly blocks billing of expired medicine batches.
  - Automated double-entry accounting voucher creation (`VOC/SAL/[InvNumber]`).
  - Audit log emission for every generated invoice.
  - Printable invoice formatted for thermal paper (80mm) and standard A4/A5 receipts.
- **Database Tables Touched:** `sale`, `saleitem`, `batch`, `stockadjustment`, `customer`, `doctor`, `journalentry`, `journalline`, `ledger`, `auditlog`.

#### Module 4: Counter Sale (Fast OTC Dispensing)
- **Source Files:** `src/app/counter-sale/*`
- **Features Implemented:**
  - Streamlined walk-in customer checkout optimized for rapid single- or few-item transactions.
  - Auto-calculated balance change for cash payments.
  - Reuses the robust, concurrency-protected `processSale` transaction engine with `source = 'COUNTER'`.
- **Database Tables Touched:** Same as POS Billing.

#### Module 5: Inventory & Batch Management
- **Source Files:** `src/app/inventory/*`, `src/app/inventory/actions.ts`, `src/lib/services/inventory-service.ts`
- **Features Implemented:**
  - Complete master list of medicines with search, category filtering, and stock health badges.
  - Batch-level tracking: Batch Number, Expiry Date, MRP, Purchase Rate, Selling Rate, Current Stock, Rack Location.
  - Reliable FIFO / FEFO batch allocation service: automatically sorts and allocates unexpired stock by earliest expiry date.
  - Near-expiry (30/60/90 days) and expired medicine detection engine.
  - Manual stock adjustment workflow (Addition / Reduction with mandatory reason logging).
  - Concurrency-safe stock adjustment with atomic decrements and database-level `chk_batch_stock` check constraint.
  - Statutory write-off / damaged stock disposal workflow with audit logging.
- **Database Tables Touched:** `product`, `batch`, `stockadjustment`, `auditlog`.

#### Module 6: Purchases & Inward Stock
- **Source Files:** `src/app/purchases/*`, `src/app/inventory/actions.ts`
- **Features Implemented:**
  - Inward invoice entry from registered pharmaceutical vendors.
  - Vendor GSTIN and invoice validation.
  - Duplicate supplier invoice detection per FY (`vendorId`, `invoiceNumber`, `financialYearId`).
  - Dynamic product mapping: select existing product or create new drug master inline with HSN code, tax rate, and pack size.
  - Batch creation with MRP, purchase rate, selling rate, expiry date, and warehouse rack location.
  - Automated journal voucher creation: Debit Purchase Account & Input GST, Credit Vendor Account.
  - Purchase deletion with safety check: prohibits deletion if stock from the inward batch has already been sold or dispensed.
- **Database Tables Touched:** `purchase`, `purchaseitem`, `vendor`, `product`, `batch`, `stockadjustment`, `journalentry`, `journalline`, `ledger`, `auditlog`.

#### Module 7: Sales History & Invoice Reprint
- **Source Files:** `src/app/history/*`, `src/app/history/actions.ts`
- **Features Implemented:**
  - Paginated historical sales invoice list with date range and customer filters.
  - Detailed invoice view with itemized drug names, batch numbers, tax rates, discounts, and prescribing doctor.
  - Thermal receipt reprint and invoice updating.
- **Database Tables Touched:** `sale`, `saleitem`, `customer`, `doctor`, `batch`, `product`.

#### Module 8: Sales Returns & Credit Notes
- **Source Files:** `src/app/returns/*`, `src/app/returns/actions.ts`
- **Features Implemented:**
  - Original invoice lookup and validation.
  - Refund ceiling enforcement: strictly blocks refunding more than the remaining unrefunded invoice balance ($\sum \text{Refunds} \le \text{Original Total}$).
  - Sealed fiscal period protection: blocks returns against invoices in closed financial years.
  - Proportional batch stock restoration and stock adjustment logging.
  - Double-entry accounting reversal entry in matching financial year ledgers.
  - Audit log emission capturing original invoice, refunded amount, and return reason.
- **Database Tables Touched:** `salesreturn`, `sale`, `saleitem`, `batch`, `stockadjustment`, `journalentry`, `journalline`, `ledger`, `auditlog`.

#### Module 9: Customer & Patient Registry
- **Source Files:** `src/app/customers/*`
- **Features Implemented:**
  - Patient profile management: Name, Phone Number, Residential Address, GSTIN.
  - Senior citizen status tagging (for prioritized delivery and subscription care).
  - Purchase history linked to customer ledger.
- **Database Tables Touched:** `customer`, `ledger`, `sale`.

#### Module 10: Senior Care Recurring Subscriptions
- **Source Files:** `src/app/senior-care/*`
- **Features Implemented:**
  - Long-term maintenance medicine subscription management for chronic patients.
  - Custom refill frequency (e.g., 30-day cycle).
  - Next delivery date calculation and delivery status workflow (`Pending` $\rightarrow$ `Delivered`).
- **Database Tables Touched:** `subscription`, `customer`.

#### Module 11: Double-Entry Accounting & Ledger Masters
- **Source Files:** `src/app/accounting/*`, `src/lib/services/accounting-service.ts`
- **Features Implemented:**
  - Complete Chart of Accounts: Account Groups (`Assets`, `Liabilities`, `Income`, `Expenses`) and Ledgers.
  - Real-time running ledger balances.
  - Automated journal voucher generation for all sales, purchases, returns, and round-offs.
  - Manual journal voucher entry with debits-equal-credits validation.
  - Financial reports: Trial Balance, Day Book, Cash Book, Profit & Loss Statement, Balance Sheet.
  - Year-End Closing Engine: validates unclosed transactions, closes the active financial year, carries forward asset/liability balances, and rolls retained earnings into capital.
- **Database Tables Touched:** `accountgroup`, `ledger`, `journalentry`, `journalline`, `financialyear`, `auditlog`.

#### Module 12: GST & Statutory Compliance (CA Hub)
- **Source Files:** `src/app/reports/ca-compliance/*`, `src/app/reports/ca-compliance/gst-*`
- **Features Implemented:**
  - Place of Supply resolution based on State Codes (State 33 - Tamil Nadu intra-state vs inter-state IGST).
  - Multi-rate tax categorization: 0%, 5%, 12%, 18%, 28% — eliminates hardcoded 12% assumptions.
  - GSTR-1 preparation data: Table 4 (B2B invoices with recipient GSTIN), Table 7 (B2C Small), Table 9B (Credit/Debit Notes), Table 12 (HSN-wise summary), Table 13 (Document series counts).
  - GSTR-3B working paper: Outward taxable supplies, eligible ITC, Section 17(5) blocked credit reversals, net cash liability calculation.
  - GSTR-2B purchase reconciliation engine: SHA-256 file checksum calculation, duplicate file import blocking, invoice matching (`MATCHED`, `MISMATCHED_AMOUNT`, `MISMATCHED_TAX`, `MISSING_IN_BOOKS`, `MISSING_IN_PORTAL`), resolution status workflow.
  - Schedule H1 Drug Register: Form 35 compliant inspection register tracking patient address, prescriber registration number, and dispensing log. DPDP Act 2023 patient contact masking based on user role.
- **Database Tables Touched:** `gstreturnperiod`, `reconciliationrun`, `reconciliationitem`, `compliancereportexport`, `sale`, `purchase`, `product`, `batch`, `businesssettings`.

#### Module 13: System Mastery, Governance & Settings
- **Source Files:** `src/app/settings/*`, `src/app/settings/actions.ts`, `src/app/settings/business-actions.ts`
- **Features Implemented:**
  - Business licenses: Pharmacy Name, Drug License Form 20B/21B numbers, GSTIN, Address, Registered Pharmacist / Owner details.
  - Registered Medical Practitioners (Doctor) directory: Doctor Name, Medical Registration Number, Phone.
  - Pharmaceutical Vendor directory: Company Name, Contact Person, Phone, GSTIN.
  - Staff user management: Add/Delete user, PIN assignment, role assignment (`ADMIN`, `CASHIER`, `ACCOUNTANT`, `REVIEWER`).
  - Financial Year governance: Create FY, activate FY, seal/reopen FY.
- **Database Tables Touched:** `businesssettings`, `doctor`, `vendor`, `user`, `financialyear`, `auditlog`.

#### Module 14: Data Recovery, Backup & Audit Trail
- **Source Files:** `src/lib/audit.ts`, `scripts/backup-database.ts`, `scripts/restore-database.ts`
- **Features Implemented:**
  - Centralized persistent audit logging with actor identification, request correlation ID, and before/after details.
  - Automated full database backup script exporting complete schema and records into timestamped JSON archives.
  - Deterministic SHA-256 backup manifest hashing for integrity and tamper verification.
  - 30-day automated backup retention pruning.
  - Dry-run backup verification and restore script.
- **Database Tables Touched:** `auditlog`, all 24 schema tables.

---

### 3. FEATURE STATUS SUMMARY TABLE

| Module # | Feature Name | Next.js Status | Target Java Desktop Implementation | Priority |
| :---: | :--- | :---: | :--- | :---: |
| 1 | PIN Authentication & RBAC | Complete | `AuthService` + BCrypt + JavaFX Login Dialog | P0 |
| 2 | Executive Dashboard | Complete | JavaFX Dashboard with Chart & KPI Tiles | P1 |
| 3 | Fast POS Billing & H1 Guard | Complete | JavaFX Fast Grid + ESC/POS Print Driver | P0 |
| 4 | Counter Sale OTC Billing | Complete | Fast Counter Billing View with F-key shortcuts | P0 |
| 5 | Inventory & FIFO Batch Alloc | Complete | `FifoInventoryService` + Expiry Alert Monitor | P0 |
| 6 | Inward Purchases & Vendor Entry| Complete | Inward Purchase Entry View with GST calculation | P0 |
| 7 | Sales Invoice History | Complete | Historical Invoice Browser & Jasper Receipt Reprint| P1 |
| 8 | Sales Returns & Credit Notes | Complete | Return Dialog with Refund Ceiling Protection | P0 |
| 9 | Customer & Patient Registry | Complete | Patient Directory View | P1 |
| 10 | Senior Care Recurring Subscriptions| Complete | Subscription Scheduler Service | P2 |
| 11 | Double-Entry Accounting Engine| Complete | Spring Data JPA Ledger Engine & Financial Reports | P0 |
| 12 | GST Engine & CA Hub (GSTR 1/2B/3B)| Complete | GSTR Report Generator & Reconciliation Service | P0 |
| 13 | Schedule H1 Drug Register | Complete | Statutory Form 35 Inspection Register View | P0 |
| 14 | System Mastery & Settings | Complete | Settings & License Configuration Dialog | P1 |
| 15 | Backup & Disaster Recovery | Complete | Scheduled MariaDB Backup Service with SHA-256 | P0 |

