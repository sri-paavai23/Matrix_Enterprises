# DATABASE SCHEMA ANALYSIS & MIGRATION BLUEPRINT
## MariaDB 12+ Database Architecture (`pharmacy_db`)

### 1. OVERVIEW & CONNECTION PARAMETERS
- **Database Engine:** MariaDB 12.3 (InnoDB Engine)
- **Host / Port:** `localhost:3306`
- **Database Name:** `pharmacy_db`
- **User:** `root`
- **Driver in Next.js:** `@prisma/adapter-mariadb` + `mariadb`
- **Target Java Driver:** `org.mariadb.jdbc:mariadb-java-client:3.3.3` + `com.zaxxer:HikariCP:5.1.0`
- **Total Tables:** 24 Relational Tables
- **Total Foreign Keys:** 28 Foreign Key Constraints
- **Total Indexes:** 74 Performance & Lookup Indexes

---

### 2. TABLE-BY-TABLE SCHEMA SPECIFICATION

#### 1. `accountgroup`
- Primary grouping for the double-entry Chart of Accounts.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `name`: `VARCHAR(191)` NOT NULL (e.g., "Cash-in-hand", "Bank Accounts", "Duties & Taxes", "Sales Accounts")
  - `nature`: `VARCHAR(191)` NOT NULL ("Asset", "Liability", "Income", "Expense")
- **Relationships:** One-to-Many with `ledger`.

#### 2. `ledger`
- General ledger accounts maintaining real-time running balances.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `groupId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `accountgroup.id`)
  - `name`: `VARCHAR(191)` NOT NULL
  - `financialYearId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `financialyear.id`)
  - `openingBalance`: `DOUBLE` NOT NULL DEFAULT 0 $\rightarrow$ *Map to `BigDecimal` in Java*
  - `balanceType`: `VARCHAR(191)` NOT NULL ("Dr" or "Cr")
  - `currentBalance`: `DOUBLE` NOT NULL DEFAULT 0 $\rightarrow$ *Map to `BigDecimal` in Java*
- **Indexes:** `Ledger_groupId_idx`, `Ledger_financialYearId_idx`.

#### 3. `product`
- Pharmaceutical drug master registry.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `name`: `VARCHAR(191)` NOT NULL
  - `manufacturer`: `VARCHAR(191)` NOT NULL
  - `category`: `VARCHAR(191)` NOT NULL ("Antibiotics", "Analgesic", "General", etc.)
  - `form`: `VARCHAR(191)` NOT NULL DEFAULT 'TABLET' ("TABLET", "SYRUP", "CAPSULE", "INJECTION", "OINTMENT", "DROPS")
  - `hsnCode`: `VARCHAR(191)` NOT NULL (e.g., "30049099")
  - `taxRate`: `DOUBLE` NOT NULL DEFAULT 12 (0, 5, 12, 18, 28)
  - `isPrescriptionRequired`: `BOOLEAN` NOT NULL DEFAULT FALSE
  - `scheduleH1`: `BOOLEAN` NOT NULL DEFAULT FALSE (Statutory trigger for Doctor Reg No)
  - `packSize`: `INT` NOT NULL DEFAULT 1
- **Indexes:** `Product_name_idx`.

#### 4. `batch`
- Physical inventory batches with independent expiry, pricing, and stock.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `productId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `product.id`)
  - `batchNumber`: `VARCHAR(191)` NOT NULL
  - `expiryDate`: `DATETIME(3)` NOT NULL
  - `mrp`: `DOUBLE` NOT NULL $\rightarrow$ *Map to `BigDecimal` in Java*
  - `purchasePrice`: `DOUBLE` NOT NULL $\rightarrow$ *Map to `BigDecimal` in Java*
  - `sellingPrice`: `DOUBLE` NOT NULL DEFAULT 0 $\rightarrow$ *Map to `BigDecimal` in Java*
  - `currentStock`: `INT` NOT NULL (Restricted by `chk_batch_stock CHECK (currentStock >= 0)`)
  - `locationRack`: `VARCHAR(191)` NULL
  - `createdAt`: `DATETIME(3)` NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
  - `updatedAt`: `DATETIME(3)` NOT NULL
- **Physical Constraints:** `CONSTRAINT chk_batch_stock CHECK (currentStock >= 0)`
- **Indexes:** `Batch_productId_idx`, `idx_batch_prod_num (productId, batchNumber)`, `idx_batch_expiry (expiryDate)`.

#### 5. `sale`
- Sales transactions (POS, Counter Sale, Senior Care).
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `invoiceNumber`: `VARCHAR(191)` NOT NULL UNIQUE
  - `customerId`: `VARCHAR(191)` NULL (FK $\rightarrow$ `customer.id`)
  - `doctorId`: `VARCHAR(191)` NULL (FK $\rightarrow$ `doctor.id`)
  - `totalAmount`: `DOUBLE` NOT NULL $\rightarrow$ *Map to `BigDecimal` in Java*
  - `totalProfit`: `DOUBLE` NOT NULL $\rightarrow$ *Map to `BigDecimal` in Java*
  - `totalTax`: `DOUBLE` NOT NULL $\rightarrow$ *Map to `BigDecimal` in Java*
  - `paymentMode`: `VARCHAR(191)` NOT NULL DEFAULT 'CASH' ("CASH", "UPI", "CARD")
  - `roundOff`: `DOUBLE` NOT NULL DEFAULT 0 $\rightarrow$ *Map to `BigDecimal` in Java*
  - `source`: `VARCHAR(191)` NOT NULL DEFAULT 'POS' ("POS", "COUNTER", "SENIOR_CARE")
  - `financialYearId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `financialyear.id`)
  - `createdAt`: `DATETIME(3)` NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
- **Indexes:** `Sale_customerId_idx`, `Sale_doctorId_idx`, `Sale_financialYearId_idx`, `Sale_invoiceNumber_key`.

#### 6. `saleitem`
- Itemized lines within a sale invoice.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `saleId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `sale.id` ON DELETE CASCADE)
  - `batchId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `batch.id`)
  - `quantity`: `INT` NOT NULL
  - `unitPrice`: `DOUBLE` NOT NULL $\rightarrow$ *Map to `BigDecimal` in Java*
  - `unitPurchasePrice`: `DOUBLE` NOT NULL $\rightarrow$ *Map to `BigDecimal` in Java*
- **Indexes:** `SaleItem_batchId_idx`, `SaleItem_saleId_idx`.

#### 7. `salesreturn`
- Return transactions against previously issued sales invoices.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `originalSaleId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `sale.id`)
  - `refundAmount`: `DOUBLE` NOT NULL $\rightarrow$ *Map to `BigDecimal` in Java*
  - `reason`: `VARCHAR(191)` NOT NULL
  - `date`: `DATETIME(3)` NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
- **Indexes:** `SalesReturn_originalSaleId_idx`.

#### 8. `purchase`
- Inward vendor purchase invoices.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `vendorId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `vendor.id`)
  - `invoiceNumber`: `VARCHAR(191)` NOT NULL (Supplier Invoice #)
  - `totalAmount`: `DOUBLE` NOT NULL $\rightarrow$ *Map to `BigDecimal` in Java*
  - `status`: `VARCHAR(191)` NOT NULL ("Received", "Draft")
  - `financialYearId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `financialyear.id`)
  - `date`: `DATETIME(3)` NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
- **Indexes:** `Purchase_vendorId_idx`, `Purchase_financialYearId_idx`, `idx_purchase_vendor_inv_fy (vendorId, invoiceNumber, financialYearId)`.

#### 9. `purchaseitem`
- Itemized drug entries on an inward vendor invoice.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `purchaseId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `purchase.id` ON DELETE CASCADE)
  - `batchId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `batch.id`)
  - `quantity`: `INT` NOT NULL
  - `purchasePrice`: `DOUBLE` NOT NULL $\rightarrow$ *Map to `BigDecimal` in Java*
- **Indexes:** `PurchaseItem_batchId_idx`, `PurchaseItem_purchaseId_idx`.

#### 10. `journalentry`
- Double-entry accounting vouchers.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `voucherNumber`: `VARCHAR(191)` NOT NULL UNIQUE
  - `voucherType`: `VARCHAR(191)` NOT NULL ("Sales", "Purchase", "Sales Return", "Journal")
  - `date`: `DATETIME(3)` NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
  - `financialYearId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `financialyear.id`)
  - `narration`: `VARCHAR(191)` NULL
  - `saleId`: `VARCHAR(191)` NULL UNIQUE (FK $\rightarrow$ `sale.id`)
  - `purchaseId`: `VARCHAR(191)` NULL UNIQUE (FK $\rightarrow$ `purchase.id`)
- **Indexes:** `JournalEntry_financialYearId_idx`, `JournalEntry_voucherNumber_key`.

#### 11. `journalline`
- Individual Debit/Credit line items for double-entry balance.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `journalEntryId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `journalentry.id` ON DELETE CASCADE)
  - `ledgerId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `ledger.id`)
  - `debit`: `DOUBLE` NOT NULL DEFAULT 0 (Restricted by `chk_journalline_debit CHECK (debit >= 0)`)
  - `credit`: `DOUBLE` NOT NULL DEFAULT 0 (Restricted by `chk_journalline_credit CHECK (credit >= 0)`)
- **Physical Constraints:** `chk_journalline_debit`, `chk_journalline_credit`
- **Indexes:** `JournalLine_journalEntryId_idx`, `JournalLine_ledgerId_idx`.

#### 12. `stockadjustment`
- Audit log of every physical inventory change.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `batchId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `batch.id`)
  - `type`: `VARCHAR(191)` NOT NULL ("Addition", "Reduction")
  - `reason`: `VARCHAR(191)` NOT NULL (e.g., "Sale INV-...", "Expiry Write-Off", "Damage", "Inward Stock")
  - `quantity`: `INT` NOT NULL
  - `createdAt`: `DATETIME(3)` NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
- **Indexes:** `StockAdjustment_batchId_idx`.

#### 13. `customer`
- Patient directory.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `name`: `VARCHAR(191)` NOT NULL
  - `phone`: `VARCHAR(191)` NULL
  - `address`: `VARCHAR(191)` NULL
  - `gstin`: `VARCHAR(191)` NULL
  - `isSeniorCitizen`: `BOOLEAN` NOT NULL DEFAULT FALSE
  - `ledgerId`: `VARCHAR(191)` NULL (FK $\rightarrow$ `ledger.id`)
- **Indexes:** `Customer_ledgerId_idx`, `idx_customer_phone (phone)`.

#### 14. `doctor`
- Prescribing Registered Medical Practitioners.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `name`: `VARCHAR(191)` NOT NULL
  - `registrationNumber`: `VARCHAR(191)` NOT NULL (Medical Council Reg No)
  - `phone`: `VARCHAR(191)` NULL

#### 15. `vendor`
- Pharmaceutical distribution companies & suppliers.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `companyName`: `VARCHAR(191)` NOT NULL
  - `contactPerson`: `VARCHAR(191)` NOT NULL
  - `phone`: `VARCHAR(191)` NOT NULL
  - `gstin`: `VARCHAR(191)` NOT NULL
  - `ledgerId`: `VARCHAR(191)` NULL (FK $\rightarrow$ `ledger.id`)
- **Indexes:** `Vendor_ledgerId_idx`.

#### 16. `financialyear`
- Fiscal accounting and statutory tax years.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `name`: `VARCHAR(191)` NOT NULL (e.g., "FY 2026-27")
  - `startDate`: `DATETIME(3)` NOT NULL
  - `endDate`: `DATETIME(3)` NOT NULL
  - `isActive`: `BOOLEAN` NOT NULL DEFAULT FALSE
  - `isClosed`: `BOOLEAN` NOT NULL DEFAULT FALSE (Seals backdated posting)

#### 17. `businesssettings`
- Pharmacy organization credentials and drug licenses.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY DEFAULT '1'
  - `pharmacyName`: `VARCHAR(191)` NOT NULL
  - `dlNumber`: `VARCHAR(191)` NOT NULL (Drug License Form 20B)
  - `dlNumber2`: `VARCHAR(191)` NOT NULL DEFAULT '' (Drug License Form 21B)
  - `gstin`: `VARCHAR(191)` NOT NULL
  - `contactInfo`: `VARCHAR(191)` NOT NULL
  - `ownerDetails`: `VARCHAR(191)` NOT NULL
  - `updatedAt`: `DATETIME(3)` NOT NULL

#### 18. `user`
- Staff credentials & access control.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `name`: `VARCHAR(191)` NOT NULL
  - `pinCode`: `VARCHAR(191)` NOT NULL (Salted `scrypt` hash or upgraded BCrypt hash)
  - `role`: `VARCHAR(191)` NOT NULL ("ADMIN", "CASHIER", "ACCOUNTANT", "REVIEWER")
  - `isActive`: `BOOLEAN` NOT NULL DEFAULT TRUE
  - `createdAt`: `DATETIME(3)` NOT NULL DEFAULT CURRENT_TIMESTAMP(3)

#### 19. `auditlog`
- Immutable append-only audit trail.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `actorId`: `VARCHAR(191)` NULL
  - `actorName`: `VARCHAR(191)` NULL
  - `actorRole`: `VARCHAR(191)` NULL
  - `action`: `VARCHAR(191)` NOT NULL ("CREATE_SALE", "STOCK_ADJUSTMENT", "DELETE_PURCHASE", "SALE_RETURN", etc.)
  - `entityType`: `VARCHAR(191)` NOT NULL
  - `entityId`: `VARCHAR(191)` NULL
  - `reason`: `TEXT` NULL
  - `details`: `TEXT` NULL
  - `ipAddress`: `VARCHAR(191)` NULL
  - `correlationId`: `VARCHAR(191)` NULL
  - `timestamp`: `DATETIME(3)` NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
- **Indexes:** `AuditLog_action_idx`, `AuditLog_entity_idx`, `AuditLog_actor_idx`, `AuditLog_timestamp_idx`.

#### 20. `subscription`
- Senior citizen recurring medicine deliveries.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `customerId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `customer.id`)
  - `medicines`: `VARCHAR(191)` NOT NULL
  - `frequencyDays`: `INT` NOT NULL DEFAULT 30
  - `nextDeliveryDate`: `DATETIME(3)` NOT NULL
  - `deliveryStatus`: `VARCHAR(191)` NOT NULL DEFAULT 'Pending'
  - `isActive`: `BOOLEAN` NOT NULL DEFAULT TRUE
  - `createdAt`: `DATETIME(3)` NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
- **Indexes:** `Subscription_customerId_idx`.

#### 21. `gstreturnperiod`
- Monthly/Quarterly statutory GST return filing periods.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `financialYearId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `financialyear.id`)
  - `returnType`: `VARCHAR(191)` NOT NULL ("GSTR1", "GSTR3B", "GSTR9")
  - `periodMonth`: `INT` NOT NULL (1–12)
  - `periodYear`: `INT` NOT NULL (e.g., 2026)
  - `status`: `VARCHAR(191)` NOT NULL DEFAULT 'DRAFT' ("DRAFT", "FILED", "LOCKED")
  - `filingDate`: `DATETIME(3)` NULL
  - `arnNumber`: `VARCHAR(191)` NULL
  - `totalTaxableAmount`: `DECIMAL(14,2)` NOT NULL DEFAULT 0.00
  - `totalCgst`: `DECIMAL(14,2)` NOT NULL DEFAULT 0.00
  - `totalSgst`: `DECIMAL(14,2)` NOT NULL DEFAULT 0.00
  - `totalIgst`: `DECIMAL(14,2)` NOT NULL DEFAULT 0.00
  - `totalCess`: `DECIMAL(14,2)` NOT NULL DEFAULT 0.00
  - `itcClaimed`: `DECIMAL(14,2)` NOT NULL DEFAULT 0.00
  - `notes`: `TEXT` NULL
  - `createdAt`: `DATETIME(3)` NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
  - `updatedAt`: `DATETIME(3)` NOT NULL
- **Unique Constraint:** `@@unique([financialYearId, returnType, periodYear, periodMonth])`

#### 22. `reconciliationrun`
- Purchase vs GSTR-2B automated reconciliation runs.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `financialYearId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `financialyear.id`)
  - `gstReturnPeriodId`: `VARCHAR(191)` NULL (FK $\rightarrow$ `gstreturnperiod.id`)
  - `runType`: `VARCHAR(191)` NOT NULL ("GSTR2B_PURCHASE_RECON", etc.)
  - `status`: `VARCHAR(191)` NOT NULL DEFAULT 'COMPLETED'
  - `sourceFileName`: `VARCHAR(191)` NULL
  - `sourceFileHash`: `VARCHAR(191)` NULL (SHA-256 Checksum preventing duplicate imports)
  - `totalRecords`: `INT` NOT NULL DEFAULT 0
  - `matchedRecords`: `INT` NOT NULL DEFAULT 0
  - `mismatchedRecords`: `INT` NOT NULL DEFAULT 0
  - `missingInBooks`: `INT` NOT NULL DEFAULT 0
  - `missingInPortal`: `INT` NOT NULL DEFAULT 0
  - `totalBookTaxable`: `DECIMAL(14,2)` NOT NULL DEFAULT 0.00
  - `totalPortalTaxable`: `DECIMAL(14,2)` NOT NULL DEFAULT 0.00
  - `totalTaxDifference`: `DECIMAL(14,2)` NOT NULL DEFAULT 0.00
  - `executedBy`: `VARCHAR(191)` NULL
  - `createdAt`: `DATETIME(3)` NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
- **Unique Constraint:** `@@unique([financialYearId, runType, sourceFileHash])`

#### 23. `reconciliationitem`
- Line-item level discrepancy analysis from reconciliation.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `reconciliationRunId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `reconciliationrun.id` ON DELETE CASCADE)
  - `invoiceNumber`: `VARCHAR(191)` NOT NULL
  - `invoiceDate`: `DATETIME(3)` NULL
  - `counterpartyGstin`: `VARCHAR(191)` NULL
  - `counterpartyName`: `VARCHAR(191)` NULL
  - `matchStatus`: `VARCHAR(191)` NOT NULL ("MATCHED", "MISMATCHED_AMOUNT", "MISMATCHED_TAX", "MISSING_IN_BOOKS", "MISSING_IN_PORTAL")
  - `bookTaxableAmount`: `DECIMAL(14,2)` NOT NULL DEFAULT 0.00
  - `portalTaxableAmount`: `DECIMAL(14,2)` NOT NULL DEFAULT 0.00
  - `bookTaxAmount`: `DECIMAL(14,2)` NOT NULL DEFAULT 0.00
  - `portalTaxAmount`: `DECIMAL(14,2)` NOT NULL DEFAULT 0.00
  - `discrepancyReason`: `VARCHAR(191)` NULL
  - `resolutionStatus`: `VARCHAR(191)` NOT NULL DEFAULT 'PENDING'
  - `resolvedAt`: `DATETIME(3)` NULL
  - `resolvedBy`: `VARCHAR(191)` NULL

#### 24. `compliancereportexport`
- Immutable generated compliance artifacts & audit trails.
- **Columns:**
  - `id`: `VARCHAR(191)` PRIMARY KEY
  - `financialYearId`: `VARCHAR(191)` NOT NULL (FK $\rightarrow$ `financialyear.id`)
  - `gstReturnPeriodId`: `VARCHAR(191)` NULL
  - `reportType`: `VARCHAR(191)` NOT NULL ("GSTR1_SUMMARY", "SCHEDULE_H1_REGISTER", "PROFIT_AND_LOSS", etc.)
  - `format`: `VARCHAR(191)` NOT NULL ("CSV", "JSON", "XLSX", "PDF")
  - `dateFrom`: `DATETIME(3)` NOT NULL
  - `dateTo`: `DATETIME(3)` NOT NULL
  - `recordCount`: `INT` NOT NULL DEFAULT 0
  - `fileReference`: `VARCHAR(191)` NOT NULL
  - `fileHash`: `VARCHAR(191)` NULL (SHA-256 checksum)
  - `fileSizeBytes`: `INT` NOT NULL DEFAULT 0
  - `generatedBy`: `VARCHAR(191)` NULL
  - `status`: `VARCHAR(191)` NOT NULL DEFAULT 'GENERATED'
  - `createdAt`: `DATETIME(3)` NOT NULL DEFAULT CURRENT_TIMESTAMP(3)

---

### 3. FLYWAY MIGRATION STRATEGY

1. **Baseline Migration (`V1_0_0__Baseline_Schema.sql`):**
   - Captures the exact existing DDL of all 24 tables.
   - Preserves all physical constraints (`chk_batch_stock`, `chk_journalline_debit`, `chk_journalline_credit`).
   - Sets Flyway `baselineOnMigrate=true` and `baselineVersion=1.0.0` so live customer data is never wiped.
2. **Subsequent Migrations:**
   - Any new indexes or view additions will follow standard Flyway versioning (`V1_0_1__...sql`).

