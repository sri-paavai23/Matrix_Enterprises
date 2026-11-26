# MATRIX AI PHARMACY ERP – USER MANUAL
## Standard Operating Guide for Pharmacy Counter Staff & Technicians
### Pharmacy: Shree Velammal Pharmacy | Drug Licenses: 20B/TN-CBE-10293, 21B/TN-CBE-10294 | GSTIN: 33AAAAA0000A1Z5

---

## 1. System Overview & Quick Launch

Matrix AI Pharmacy ERP is a high-speed, local Windows desktop application designed specifically for retail pharmacies in India. It requires no web browser and operates 100% offline without needing an active internet connection.

### How to Launch the Application
1. Double-click the **Matrix AI Pharmacy ERP** shortcut on your Windows desktop.
2. Alternatively, open the Windows Start Menu, navigate to **Matrix AI**, and click **Matrix AI Pharmacy ERP**.
3. The application will initialize the local database connection and present the **Main Shell Interface**.

---

## 2. Global Keyboard Shortcuts Reference

Matrix AI is designed for mouse-free, high-speed billing operations:

| Key | Screen / Action | Purpose |
|:---:|:---|:---|
| **F1** | Dashboard | View day totals, low stock, and upcoming expiries |
| **F2** | POS Billing | Main counter billing screen |
| **F3** | Counter Sale | Fast OTC (Over-The-Counter) cash billing |
| **F4** | Inventory | Search medicines, check batches, pack sizes, rack locations |
| **F5** | Purchases | Record inward distributor invoices and batch arrivals |
| **F6** | Sales Returns | Process customer returns, generate Credit Notes |
| **F7** | Sales Invoices | View historical bills and reprint receipts |
| **F8** | Accounting | General ledger, trial balance, and vouchers |
| **F9** | GST Compliance | Tax registers, HSN summary, and GSTR reconciliations |
| **F10** | Schedule H1 | Statutory drug register inspection and drug audit export |
| **F11** | Settings | Pharmacy details, license numbers, printer configuration |
| **F12** | Backup | Create manual encrypted JSON backup |
| **Esc** | Lock Session | Instantly locks the terminal for security |
| **Enter** | Complete & Print | Finalizes invoice and sends ESC/POS thermal command |

---

## 3. POS Counter Billing (F2)

### Step 3.1: Searching Medicines & FEFO Selection
1. Place cursor in the **Search Medicine** field (auto-focused on screen open).
2. Type 3 or more letters of brand name, generic name, or barcode.
3. The system automatically lists available stock sorted by **FEFO (First-Expiry, First-Out)**:
   - Earliest expiring batches are suggested first.
   - Expired batches are automatically grayed out and blocked from sale.
4. Select the batch using `Up`/`Down` arrows and press `Enter`.

### Step 3.2: Quantity & Pricing
1. Enter the requested quantity.
2. The system checks available batch stock:
   - If requested quantity exceeds batch stock, the system alerts the cashier or allocates from the next earliest batch.
3. Selling price and MRP are loaded automatically.
4. Discounts (if approved) can be entered as a percentage or direct amount.

### Step 3.3: Doctor & Schedule H1 Compliance
1. For Schedule H or Schedule H1 drugs, the system mandates:
   - **Doctor Name** & **Medical Council Registration Number**.
   - **Patient Name** & Contact Info.
2. The cashier cannot finalize the sale until doctor credentials are provided. All Schedule H1 sales are logged automatically to the Schedule H1 Register (F10).

### Step 3.4: Payment Modes & Receipt Printing
1. Supported payment modes:
   - **CASH** (with auto-calculated tender amount and change).
   - **UPI / QR** (stores transaction UTR reference).
   - **CARD** (debit/credit card machine reference).
   - **CREDIT** (charged to customer ledger for senior citizens/regulars).
2. Press `Enter` or click **Complete Sale (Enter)**:
   - The invoice number is sequentially allocated (e.g., `INV-2026-0001`).
   - Thermal receipt is printed instantly on 80mm ESC/POS printer.
   - Stock is immediately deducted from the batch.
   - Real-time double-entry accounting journal is created in the background.

---

## 4. Sales Returns & Credit Notes (F6)

1. Press **F6** to navigate to Sales Returns.
2. Enter the original **Invoice Number** (e.g., `INV-2026-0001`).
3. The invoice items and sold batches are displayed.
4. Select the item and enter the return quantity.
5. Select the return reason:
   - *Patient Reaction / Doctor Discontinued*
   - *Damaged / Broken Strip*
   - *Wrong Medicine Dispensed*
6. Click **Process Return**:
   - The system restores inventory to the specified batch.
   - A statutory **Credit Note (CDN)** is generated.
   - CGST and SGST output liability is credited according to GST rules.

---

## 5. Inventory & Batch Lookup (F4)

1. Press **F4** to view real-time inventory.
2. Filter by:
   - Category (Tablets, Syrups, Injections, Ointments).
   - Expiry window (Expired, Expiring in 30 Days, 60 Days, 90 Days).
   - Low stock (Below reorder level).
3. View specific details: Batch number, Expiry, Current Stock, Purchase Rate, MRP, Selling Price, and Rack Location (`RACK-A1`, `COLD-STORAGE`).
4. Click **Export to Excel** to generate a stock report.

---

## 6. Purchases Inward Entry (F5)

1. Press **F5** to open Purchase Management.
2. Select or add the Distributor / Vendor (e.g., *MedPlus Wholesale*, *Apollo Logistics*).
3. Enter Distributor Invoice Number and Date.
4. Add line items:
   - Product name.
   - Batch number (from manufacturer packaging).
   - Expiry date (MM/YYYY).
   - Received Quantity and Free Goods Quantity.
   - Purchase Rate and MRP.
   - Applicable GST % (0%, 5%, 12%, 18%, 28%).
5. Click **Post Purchase & Stock Inward**:
   - New batch records are created and added to inventory.
   - Accounts Payable entry is posted to the Vendor's ledger.
   - Input Tax Credit (ITC) is booked in GSTR-3B Table 4.

---

## 7. Schedule H1 Drug Register (F10)

Under Drugs and Cosmetics Rules (Rule 65):
1. All Schedule H1 drug sales are permanently archived.
2. Drug Inspector Statutory Inspections:
   - Press **F10**.
   - Select the inspection date range.
   - Review patient name, address, prescribing doctor, drug name, batch, and dispensed quantity.
   - Click **Print Inspection Register** or **Export Statutory CSV**.

