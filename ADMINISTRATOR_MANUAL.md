# MATRIX AI PHARMACY ERP – ADMINISTRATOR MANUAL
## System Configuration, Security, Accounting & Statutory Compliance Guide
### Pharmacy: Shree Velammal Pharmacy | Version: 1.0.0 (Java 17 LTS / JavaFX 21)

---

## 1. System Architecture & Administrative Security

Matrix AI Pharmacy ERP operates on a secured 3-tier local desktop architecture:
1. **Presentation Layer:** Hardware-accelerated JavaFX 21 desktop interface.
2. **Business Engine:** Spring Boot 3.3.4 micro-services running within the desktop process.
3. **Storage Engine:** Local MariaDB database utilizing HikariCP enterprise connection pooling and Flyway schema versioning.

---

## 2. Role-Based Access Control (RBAC)

The application enforces strict Role-Based Access Control:

| Role | Permissions & Access Scope |
|:---|:---|
| **ADMIN** | Full administrative rights across all modules. Can create users, close financial years, approve manual vouchers, modify system settings, create/restore backups, and view complete unmasked patient records. |
| **ACCOUNTANT** | Access to General Ledger, Accounting Vouchers, Financial Reports, P&L, Balance Sheet, GST Returns (GSTR-1, GSTR-3B), and GSTR-2B Reconciliation. Stock editing is restricted. |
| **CASHIER** | POS Billing, OTC Counter Sale, Customer Returns, and Batch stock viewing. Financial ledgers, settings, and user management are strictly disabled. Under DPDP Act 2023, patient contact numbers are masked. |
| **REVIEWER** | Read-only audit access for external CA, auditors, and Drug Inspectors. Can view ledgers, Schedule H1 register, and compliance reports without edit permissions. |

---

## 3. User Account Management & Password Policy

### 3.1 Creating a New Staff Account
1. Log in with an **ADMIN** account.
2. Navigate to **Settings & Mastery (F11)** > **User Management**.
3. Click **Add New User**.
4. Enter Full Name, Username, Role, and temporary password.
5. Passwords are automatically hashed using **BCrypt** with 10 salt rounds before persisting to the database. Raw text passwords are never stored in memory or disk.

### 3.2 Deactivating or Unlocking Accounts
1. In the User Management table, select the user.
2. Click **Toggle Active Status** or **Reset Password**.
3. Deactivated staff are immediately blocked from logging in.

---

## 4. Financial Year Closing & New FY Opening

The ERP maintains absolute transactional isolation between financial years:

### 4.1 Year-End Closing Workflow
1. Navigate to **Accounting (F8)** > **Fiscal Year Management**.
2. Verify that the **Trial Balance is balanced** ($\sum \text{Debits} = \sum \text{Credits}$).
3. Review the **Profit & Loss Statement**:
   $$\text{Net Profit} = \text{Operating Income} - \text{COGS} - \text{Expenses}$$
4. Click **Run Year-End Closing**:
   - The system calculates Net Profit / Loss for the year.
   - P&L balance is transferred to the **Retained Earnings / Capital Reserve** equity account.
   - Nominal accounts (Revenue, Expenses) are reset to zero for the upcoming year.
   - Balance Sheet accounts (Assets, Liabilities, Capital) roll forward as opening balances in the new Financial Year.
   - The closed year is locked as **CLOSED** (read-only) to maintain statutory audit trails.

---

## 5. GST Compliance & Statutory Reporting (F9)

### 5.1 GSTR-1 Preparation
- **Table 4 (B2B Supplies):** Invoices with registered customer GSTINs.
- **Table 7 (B2C Others):** Unregistered consumer walk-in sales summarized by Place of Supply (POS) and GST tax rate (0%, 5%, 12%, 18%).
- **Table 9B (Credit/Debit Notes):** Sales returns and purchase debit adjustments.
- **Table 12 (HSN-wise Summary):** HSN code, total quantity, total taxable value, and CGST/SGST/IGST breakdown.
- **Table 13 (Document Serial Numbers):** Serial range from start invoice to end invoice with cancellation count.

### 5.2 GSTR-3B Tax Liability & ITC
- **Table 3.1 (Outward Supplies):** Taxable turnover and tax payable.
- **Table 4 (Eligible ITC):**
  - Inward supplies liable to reverse charge (RCM).
  - All other ITC from registered medicine distributor purchases.
  - Ineligible ITC reversals under Section 17(5) and Rule 42/43.

---

## 6. Disaster Recovery & Automated Backups (F12)

### 6.1 Creating a Backup
1. Press **F12** or click **Backup & Disaster Rec**.
2. Click **Create Immediate Secure Backup**.
3. The system generates a timestamped snapshot in `backups/`:
   `pharmacy_db_backup_YYYY-MM-DD_HH-mm-ss.json`
4. The system calculates a cryptographic **SHA-256 checksum** of the data and writes a companion `.sha256` integrity manifest.

### 6.2 Restoring from Backup
1. In the Backup Management screen, select the desired backup file.
2. Click **Verify Integrity**:
   - The engine recomputes the SHA-256 hash. If any byte was altered or corrupted, the restore is blocked.
3. If verified, click **Restore Snapshot**:
   - The database transaction wraps the restore, clears staging tables, restores records, and re-validates constraints.

