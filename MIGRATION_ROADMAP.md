# MATRIX AI PHARMACY ERP – COMPLETE JAVA MIGRATION ROADMAP
## Phased Execution Plan, Feature Checklist & Delivery Milestones

---

### 1. PHASED EXECUTION TIMELINE & MILESTONES

```
┌────────────────────────────────────────────────────────────────────────┐
│ PHASE 1: Code Audit & Architecture Baseline [COMPLETED]                │
│  - Document all existing features, schemas, and business rules         │
│  - Deliverables: EXISTING_FEATURES.md, DATABASE_SCHEMA_ANALYSIS.md,    │
│    BUSINESS_LOGIC_DOCUMENTATION.md, JAVA_MIGRATION_ARCHITECTURE.md     │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
┌───────────────────────────────────▼────────────────────────────────────┐
│ PHASE 2: Maven Infrastructure & Spring Boot / JavaFX Bootstrap         │
│  - Create pom.xml with OpenJDK 17/21 LTS, Spring Boot 3, JavaFX 21     │
│  - Configure HikariCP connection pool on localhost:3306/pharmacy_db    │
│  - Establish FxWeaver Spring-JavaFX integration & primary stage shell │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
┌───────────────────────────────────▼────────────────────────────────────┐
│ PHASE 3: Database Mapping & Flyway Baseline Migration                  │
│  - Configure Flyway baseline (V1_0_0) targeting live MariaDB schema    │
│  - Generate all 24 JPA Entities with BigDecimal monetary precision     │
│  - Implement Spring Data JPA repositories with atomic stock queries    │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
┌───────────────────────────────────▼────────────────────────────────────┐
│ PHASE 4: Core Business Logic & Domain Services Porting                 │
│  - Port PosBillingService with atomic stock deduction & expiry guard   │
│  - Port FifoInventoryService (FEFO/FIFO unexpired allocation)          │
│  - Port Double-Entry Accounting Ledger Engine (Balanced vouchers)      │
│  - Port GST Place of Supply & multi-rate engine (0%, 5%, 12%, 18%, 28%)│
│  - Port Schedule H1 prescriber verification & DPDP Act masking         │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
┌───────────────────────────────────▼────────────────────────────────────┐
│ PHASE 5: Desktop User Interface & Keyboard Navigation Construction     │
│  - Build FXML views: POS Billing, Inward Purchases, Returns, Masters   │
│  - Wire keyboard shortcuts (F2 Search, F4 Doctor, F5 Patient, F12 Print│
│  - Implement high-contrast responsive CSS theme (Dark/Light)           │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
┌───────────────────────────────────▼────────────────────────────────────┐
│ PHASE 6: Hardware Printing & Reporting Engine Integration              │
│  - Direct ESC/POS 80mm thermal receipt raw byte streaming driver       │
│  - JasperReports templates for Form 35 Schedule H1 Register            │
│  - Apache POI / PDFBox CA compliance export hub (GSTR-1, GSTR-3B)      │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
┌───────────────────────────────────▼────────────────────────────────────┐
│ PHASE 7: QA Automation & Concurrency Testing                           │
│  - JUnit 5 unit tests for GST, FIFO, and accounting invariant math     │
│  - TestFX automated UI keypress simulation                             │
│  - Multi-threaded concurrent cashier race condition test suite         │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
┌───────────────────────────────────▼────────────────────────────────────┐
│ PHASE 8: Native Desktop Packaging & Deployment                         │
│  - Run `jlink` to build minimal stripped embedded JRE                  │
│  - Run `jpackage` to compile standalone Windows executable (.exe / msi)│
│  - Deploy on cashier workstations; verify zero external dependencies   │
└────────────────────────────────────────────────────────────────────────┘
```

---

### 2. FEATURE-BY-FEATURE MIGRATION CHECKLIST

| # | Next.js Source File(s) | Target Java / Spring Boot Class | Migration Task Description | Status |
| :-: | :--- | :--- | :--- | :---: |
| 1 | `src/lib/auth.ts`, `src/middleware.ts` | `AuthService.java`, `SecurityConfig.java` | Salted `scrypt` / BCrypt PIN auth, rate-limiting, session context | [ ] Ready |
| 2 | `src/app/dashboard/*` | `DashboardController.java`, `DashboardView.fxml` | Daily sales, profit, active medicines KPI cards & visual chart | [ ] Ready |
| 3 | `src/app/pos/*`, `actions.ts` | `PosBillingController.java`, `PosBillingService.java` | POS fast billing, F-key shortcuts, thermal ESC/POS receipt streaming | [ ] Ready |
| 4 | `src/app/counter-sale/*` | `CounterSaleController.java`, `CounterView.fxml` | Rapid walk-in OTC billing with instant change calculation | [ ] Ready |
| 5 | `src/lib/services/inventory-service.ts` | `FifoInventoryService.java` | FEFO/FIFO unexpired allocation, near-expiry & expired monitor | [ ] Ready |
| 6 | `src/app/inventory/actions.ts` | `InventoryController.java`, `StockService.java` | Stock adjustments, rack tagging, expiry write-off with audit log | [ ] Ready |
| 7 | `src/app/purchases/*` | `PurchaseEntryController.java`, `PurchaseService.java` | Vendor invoice inward, supplier invoice deduplication, tax calculation | [ ] Ready |
| 8 | `src/app/returns/*` | `SalesReturnController.java`, `SalesReturnService.java` | Sales returns, refund ceiling check, batch stock restoration | [ ] Ready |
| 9 | `src/app/history/*` | `SalesHistoryController.java`, `HistoryView.fxml` | Historical invoice viewer, customer search, receipt reprinting | [ ] Ready |
| 10 | `src/lib/services/accounting-service.ts` | `AccountingLedgerService.java` | Double-entry journal voucher generator ($\sum\text{Dr} = \sum\text{Cr}$) | [ ] Ready |
| 11 | `src/app/accounting/*` | `AccountingReportsController.java` | Day Book, Cash Book, Trial Balance, P&L, Balance Sheet | [ ] Ready |
| 12 | `src/app/accounting/year-end-actions.ts` | `YearEndClosingService.java` | Fiscal year closing wizard, retained earnings & rollover balances | [ ] Ready |
| 13 | `src/app/reports/ca-compliance/gst-*` | `GstEngineService.java`, `GstrReportService.java` | Multi-rate GST engine, POS State 33 rules, GSTR-1 & 3B exports | [ ] Ready |
| 14 | `src/app/reports/ca-compliance/recon-*` | `GstrReconciliationService.java` | GSTR-2B purchase recon, SHA-256 duplicate import prevention | [ ] Ready |
| 15 | `src/app/reports/ca-compliance/h1-*` | `ScheduleH1Service.java`, `H1RegisterView.fxml` | Form 35 Schedule H1 Drug Register with DPDP patient masking | [ ] Ready |
| 16 | `src/app/senior-care/*` | `SeniorCareService.java`, `SeniorCareView.fxml` | Chronic patient recurring subscriptions & refill scheduler | [ ] Ready |
| 17 | `src/app/customers/*` | `CustomerController.java`, `CustomerView.fxml` | Patient directory, phone lookup, senior citizen tags | [ ] Ready |
| 18 | `src/app/settings/*` | `SettingsController.java`, `SettingsView.fxml` | Drug license Form 20B/21B, GSTIN, Doctor & Vendor registries | [ ] Ready |
| 19 | `src/lib/audit.ts` | `AuditLogService.java` | Dual-write immutable audit logging for all critical operations | [ ] Ready |
| 20 | `scripts/backup-database.ts` | `DatabaseBackupService.java` | Automated scheduled MariaDB backup dump with SHA-256 integrity | [ ] Ready |

---

### 3. PACKAGING & ZERO-DEPENDENCY DEPLOYMENT (`jpackage`)

To satisfy the non-negotiable requirement of eliminating Node.js, Next.js, and external prerequisites on client machines:
1. **Maven Build:**
   ```bash
   mvn clean package -DskipTests
   ```
2. **Minimal Embedded JRE Generation (`jlink`):**
   ```bash
   jlink --module-path "$JAVA_HOME/jmods" \
         --add-modules java.base,java.sql,java.desktop,javafx.controls,javafx.fxml \
         --strip-debug --no-man-pages --no-header-files \
         --output target/custom-jre
   ```
3. **Windows Installer Generation (`jpackage`):**
   ```bash
   jpackage --type exe \
            --name "MatrixAIPharmacy" \
            --app-version "1.0.0" \
            --runtime-image target/custom-jre \
            --input target/ \
            --main-jar matrix-pharmacy-1.0.0.jar \
            --main-class com.matrixai.MatrixAIApplication \
            --win-shortcut --win-menu \
            --dest dist/
   ```
   **Output:** Standalone `dist/MatrixAIPharmacySetup.exe` that installs and runs directly on Windows 10/11 with zero external dependencies.

---

### 4. ACCEPTANCE GATES & VERIFICATION CRITERIA

- [ ] **Gate 1 (Zero Web/AI Artifacts):** No Next.js, React, Node runtime, Tailwind, Groq, Whisper, or FAISS in the production build.
- [ ] **Gate 2 (Database Continuity):** Full interoperability with live `pharmacy_db` on MariaDB localhost:3306 without data migration loss.
- [ ] **Gate 3 (Transaction Integrity):** Multi-threaded concurrent sales test passes with zero negative inventory and no race condition anomalies.
- [ ] **Gate 4 (Double-Entry Balance):** 100% of generated journal vouchers balance down to ₹0.00.
- [ ] **Gate 5 (Thermal Printing):** Fast ESC/POS receipt generation completes in < 250ms on standard 80mm printers.
- [ ] **Gate 6 (Statutory Drug Compliance):** Physically prevents dispensing expired batches and validates doctor credentials for Schedule H1 prescriptions.

