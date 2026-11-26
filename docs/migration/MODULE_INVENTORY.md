# COMPLETE MODULE INVENTORY
**System:** Shree Velammal Pharmacy ERP  
**Document Revision:** 1.0.0  
**Status:** Comprehensive Catalog of All Application Modules  

---

## 1. Module Classification & Lifecycle Summary

| Module Name | File Location | Client Component | Server Actions / APIs | Current Status | Primary Responsibility |
| :--- | :--- | :--- | :--- | :---: | :--- |
| **Authentication** | `src/app/login` | `LoginClient.tsx` | `actions.ts` | Partially Implemented | User identification, PIN entry, session cookies. (Action was stubbed; needs real hash & cookie issuance). |
| **Dashboard** | `src/app/dashboard` | `ChartFilter.tsx`, `DashboardChart.tsx` | Inline Server Component | Fully Implemented | Real-time sales, net revenue, low stock count, 90-day expiry counter, daily/weekly charts. |
| **POS Billing** | `src/app/pos` | `PosClient.tsx` | `actions.ts:processSale` | Fully Implemented | Prescription checkout, Schedule H1 doctor check, inclusive GST math, thermal print modal. |
| **Counter Sale** | `src/app/counter-sale`| `CounterSaleClient.tsx` | `pos/actions.ts:processSale` | Fully Implemented | High-speed OTC keyboard-driven billing, barcode/name search, manual price override. |
| **Inventory** | `src/app/inventory` | `InventoryClient.tsx` | `actions.ts:adjustStock` | Fully Implemented | Real-time batch stock tracking, expiry alerts, manual addition/reduction adjustments. |
| **Purchases** | `src/app/purchases` | `PurchasesClient.tsx` | `inventory/actions.ts:processPurchaseInvoice` | Fully Implemented | Inward vendor bills, batch creation, purchase cost recording, vendor ledger posting. |
| **Sales History** | `src/app/history` | `HistoryClient.tsx` | `actions.ts:updateSale` | Fully Implemented | Bill searching, bill reprint, sale alteration with stock and ledger reversals. |
| **Sales Returns** | `src/app/returns` | `ReturnsClient.tsx` | `actions.ts:processSalesReturn` | Fully Implemented | Refund validation against original bill, refund ceiling cap, stock restoration, voucher reversal. |
| **Customers** | `src/app/customers` | `CustomersClient.tsx` | Direct Prisma Server Fetch | Fully Implemented | Patient directory, total spend tracking, senior care enrollment flag. |
| **Senior Care** | `src/app/senior-care` | `SeniorCareClient.tsx` | `actions.ts:generateDeliveryInvoice` | Fully Implemented | Monthly medicine refill subscriptions, delivery status workflow, automated FIFO billing. |
| **Ledger Masters**| `src/app/accounting/masters` | `MastersClient.tsx` | `accounting/actions.ts:addAccountGroup, addLedger` | Fully Implemented | Chart of Accounts hierarchy, ledger creation per financial year, Dr/Cr balance definition. |
| **CA & Compliance**| `src/app/reports/ca-compliance` | `CaComplianceClient.tsx` | `actions.ts`, `gst-actions.ts`, `h1-actions.ts`, `operations-actions.ts` | Fully Implemented | 5 sub-suites: Trial Balance, GSTR-1, GSTR-3B, GSTR-2B Recon, Schedule H1, Stock Valuation. |
| **General Reports**| `src/app/reports` | `ReportsClient.tsx` | Server Component queries | Fully Implemented | Revenue vs profit analytics, H1 drug listing, daybook register, CSV/Print exports. |
| **Settings / Mastery**| `src/app/settings` | `SettingsClient.tsx` | `actions.ts`, `business-actions.ts`, `year-end-actions.ts` | Fully Implemented | Pharmacy drug licenses, user PIN setup, FY activation, year-end fiscal closing wizard. |

---

## 2. Deep Dive: Component & Action Details

### 2.1 POS Billing (`src/app/pos`)
- **Key Files**: `page.tsx`, `PosClient.tsx`, `actions.ts`
- **Features**:
  - Auto-complete search across generic medicine name, brand, batch number, rack location.
  - Interactive cart with quantity multipliers and pack size divisors.
  - Schedule H1 validation: Requires `doctorId` or new doctor creation if any cart medicine has `scheduleH1 === true`.
  - Inclusive tax breakdown based on medicine `taxRate` (default 12%).
  - Immediate journal voucher generation: Debits payment account (Cash, Bank, UPI), credits `Sales Account`, credits `Output GST 12%`, adjusts `Round Off`.
  - Direct integration with browser print for 80mm thermal receipt printing.

### 2.2 Counter Sale (`src/app/counter-sale`)
- **Key Files**: `page.tsx`, `CounterSaleClient.tsx`
- **Features**:
  - Built specifically for high-volume OTC walk-in counters.
  - Keyboard navigation: Arrow keys to navigate search results, Enter to add to cart, hotkey to trigger checkout.
  - Default walk-in customer with optional instant registration.
  - Manual grand total override with automatic difference attributed to `Round Off` ledger.

### 2.3 Inventory & Batches (`src/app/inventory`)
- **Key Files**: `page.tsx`, `InventoryClient.tsx`, `actions.ts`
- **Features**:
  - Live stock level monitoring grouped by product and batch.
  - Status indicators: `Expired` (Red), `Critical` (<30 days), `Warning` (<90 days), `Good`.
  - Stock Adjustment Dialog: Allows additions or reductions with reasons (`Damage`, `Expired Stock`, `Stock Count Correction`) and audit tracking.

### 2.4 Purchases & Inward (`src/app/purchases`)
- **Key Files**: `page.tsx`, `PurchasesClient.tsx`, `inventory/actions.ts`
- **Features**:
  - Inward invoice metadata: Vendor, Invoice Number, Invoice Date, Round Off, Grand Total.
  - Dual line-item entry: Select existing medicine or dynamically define new product master.
  - Captures Batch Number, Expiry Date, Purchase Price, MRP, Selling Price, Pack Size, Rack Location.
  - Automatically posts double-entry journal voucher debiting `Purchase Accounts` and `Input GST` and crediting `Sundry Creditor`.

### 2.5 Sales Returns (`src/app/returns`)
- **Key Files**: `page.tsx`, `ReturnsClient.tsx`, `actions.ts`
- **Features**:
  - Invoice search: Pulls original sale record and calculates already-refunded amounts.
  - Refund ceiling enforcement: Prohibits refund exceeding remaining balance.
  - Proportional stock restoration: Restores inventory across sale items according to the refund ratio.
  - Reversed accounting journal: Debits `Sales Account` and credits the payment mode ledger (`Cash`, `UPI`, `Bank`).

### 2.6 CA & Statutory Compliance (`src/app/reports/ca-compliance`)
- **Key Files**: `page.tsx`, `CaComplianceClient.tsx`, `actions.ts`, `gst-actions.ts`, `h1-actions.ts`, `operations-actions.ts`, `gst-utils.ts`, `operations-utils.ts`
- **Sub-Suites**:
  1. **Accounting Books**: Trial Balance (Dr = Cr check), General Ledger drill-down, Daybook, Cash Book, Profit & Loss Statement, Balance Sheet, Receivables (Sundry Debtors), Payables (Sundry Creditors).
  2. **GST Reports**: GSTR-1 working papers (Table 4 B2B, Table 7 B2C Others, Table 9B Credit/Debit Notes, Table 12 HSN Summary, Table 13 Document Registers), GSTR-3B monthly summary (Table 3.1 Outward supplies, Table 4 Eligible ITC & blocked credits under Sec 17(5)).
  3. **GSTR-2B Automated Reconciliation**: File upload of portal purchases, SHA-256 duplicate import prevention, 5-status reconciliation matrix (`MATCHED`, `MISMATCHED_AMOUNT`, `MISMATCHED_TAX`, `MISSING_IN_BOOKS`, `MISSING_IN_PORTAL`), resolution workflow.
  4. **Operations & Registers**: Detailed Sales Register with itemized profit margins, Detailed Purchase Register, Batch-wise inventory valuation (FIFO cost vs MRP realization), Expiry & Damaged stock loss reports.
  5. **Schedule H1 Register**: Statutory Drug Inspector register tracking Doctor Reg No, Patient Details, Batch, and Dispensing Pharmacist.

### 2.7 Senior Care Subscriptions (`src/app/senior-care`)
- **Key Files**: `page.tsx`, `SeniorCareClient.tsx`, `actions.ts`
- **Features**:
  - Recurring monthly medicine refills for elderly and chronic care patients.
  - Prescription medicine list stored as JSON.
  - Next delivery date scheduling and courier delivery tracking (`Pending` ➔ `Dispatched` ➔ `Delivered`).
  - Automated FIFO batch deduction and invoice creation upon clicking `Generate Invoice`.

### 2.8 Mastery & Settings (`src/app/settings`)
- **Key Files**: `page.tsx`, `SettingsClient.tsx`, `actions.ts`, `business-actions.ts`, `accounting/year-end-actions.ts`
- **Features**:
  - Pharmacy credential management (Name, Drug Licenses 20B/21B, GSTIN, Contact).
  - User PIN and Role management (`ADMIN`, `CASHIER`, `ACCOUNTANT`, `REVIEWER`).
  - Financial Year management: Creation, activation, and status toggling.
  - Year-End Closing Wizard: Validates Trial Balance balance, closes nominal accounts to Retained Earnings, carries real/personal balances forward to the next FY, and seals the closed period.
  - Emergency FY Reopen: Requires mandatory administrative justification for statutory compliance audits.

