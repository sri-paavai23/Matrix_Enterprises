# JAVA APPLICATION ARCHITECTURE & MODULAR DESIGN
## Enterprise Desktop Architecture for MATRIX AI Pharmacy Management System

---

### 1. ARCHITECTURAL OVERVIEW & PRINCIPLES
The migrated application is structured as a **Single-Process Modular Desktop Application** running on **OpenJDK 17/21 LTS**, powered by **Spring Boot 3** for dependency injection, transaction orchestration, and data access, paired with **JavaFX** for hardware-accelerated desktop presentation.

```
┌────────────────────────────────────────────────────────────────────────┐
│                      PRESENTATION LAYER (JavaFX)                       │
│  - FXML Views & CSS (Modern Responsive Flat Theme)                     │
│  - FxWeaver / Spring-managed Controller Lifecycle                      │
│  - Instant Keyboard Shortcut Router (F1–F12, Esc, Enter)               │
│  - PrintService (Direct ESC/POS Raw Streaming to 80mm Thermal Printer) │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │ Direct DTO calls
┌───────────────────────────────────▼────────────────────────────────────┐
│                    APPLICATION & SERVICE LAYER                         │
│  - @Service Spring Components with @Transactional boundaries           │
│  - POS & Counter Billing Workflows                                     │
│  - FIFO Batch Allocation Engine                                        │
│  - Double-Entry Accounting Balancing Rules                             │
│  - Statutory Compliance (Schedule H1, Drugs & Cosmetics, DPDP Act)     │
│  - GST Multi-Rate Calculation & Reconciliation                         │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │ Method Invocations
┌───────────────────────────────────▼────────────────────────────────────┐
│                   DATA ACCESS LAYER (Spring Data JPA)                  │
│  - Spring Data JPA Interfaces (`JpaRepository`, `JpaSpecification`)    │
│  - Hibernate 6 ORM with MariaDB Dialect                                │
│  - HikariCP Connection Pool (Max connections: 15, Timeout: 10s)        │
│  - Optimistic / Atomic Concurrency Enforcement (`@Modifying` Queries)  │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │ JDBC / TCP
┌───────────────────────────────────▼────────────────────────────────────┐
│               DATABASE LAYER (MariaDB 12+ on localhost:3306)           │
│  - Existing `pharmacy_db` schema (24 tables, 28 foreign keys)          │
│  - Flyway Database Migration baseline                                  │
│  - Physical check constraints: `chk_batch_stock`, `chk_journalline`    │
└────────────────────────────────────────────────────────────────────────┘
```

---

### 2. DETAILED PACKAGE STRUCTURE (`com.matrixai`)

```
com.matrixai
├── MatrixAIApplication.java                   # Main Spring Boot + JavaFX Entry Point
│
├── config                                     # Infrastructure & Lifecycle Configurations
│   ├── DataSourceConfig.java                  # HikariCP pooling configuration
│   ├── JpaHibernateConfig.java                # JPA EntityManager & transaction manager
│   ├── FxWeaverConfig.java                    # Bridge between Spring Context and JavaFX
│   ├── FlywayConfig.java                      # Flyway baseline migration config
│   └── ThermalPrinterConfig.java              # ESC/POS printer COM/USB port detection
│
├── security                                   # Authentication & Access Control
│   ├── AuthService.java                       # PIN authentication & scrypt verification
│   ├── StaffAuthenticationProvider.java       # Spring Security AuthenticationProvider
│   ├── StaffSessionContext.java               # Thread-local staff session state
│   ├── SecurityUtils.java                     # Role checks & DPDP masking helpers
│   └── UserRole.java                          # ADMIN, CASHIER, ACCOUNTANT, REVIEWER
│
├── controller                                 # JavaFX UI Controllers (FXML Handlers)
│   ├── MainLayoutController.java              # Root shell with navigation bar & session
│   ├── DashboardController.java               # Executive KPI cards & sales chart
│   ├── PosBillingController.java              # High-speed POS billing grid
│   ├── CounterSaleController.java             # Rapid OTC dispensing view
│   ├── InventoryController.java               # Stock monitoring & adjustment modal
│   ├── PurchaseEntryController.java           # Inward stock & supplier invoice entry
│   ├── SalesHistoryController.java            # Invoice archive & thermal reprint
│   ├── SalesReturnController.java             # Return billing & credit note dialog
│   ├── AccountingController.java              # Chart of accounts, vouchers & financial reports
│   ├── GstComplianceController.java           # GSTR-1, GSTR-3B, GSTR-2B recon & CA hub
│   ├── ScheduleH1Controller.java              # Form 35 Drugs inspection register
│   ├── SeniorCareController.java              # Subscription recurrences
│   └── SettingsController.java                # Drug licenses, doctors, vendors, FY closing
│
├── service                                    # Core Business Logic & Orchestration
│   ├── PosBillingService.java                 # Concurrency-safe sale commit & stock deduction
│   ├── FifoInventoryService.java              # FEFO/FIFO batch allocation & expiry checks
│   ├── PurchaseInwardService.java             # Vendor inward invoice processing
│   ├── SalesReturnService.java                # Return ceiling validation & stock restoration
│   ├── AccountingLedgerService.java           # Balanced voucher posting & report compilation
│   ├── GstEngineService.java                  # Place of supply resolution & tax categorization
│   ├── GstrReconciliationService.java         # GSTR-2B hash validation & invoice matching
│   ├── ScheduleH1Service.java                 # Form 35 inspection log generation
│   ├── SeniorCareService.java                 # Subscription schedule calculation
│   └── DatabaseBackupService.java             # Automated MariaDB dump & SHA-256 validation
│
├── repository                                 # Spring Data JPA Repositories
│   ├── ProductRepository.java
│   ├── BatchRepository.java
│   ├── SaleRepository.java
│   ├── SaleItemRepository.java
│   ├── SalesReturnRepository.java
│   ├── PurchaseRepository.java
│   ├── PurchaseItemRepository.java
│   ├── JournalEntryRepository.java
│   ├── JournalLineRepository.java
│   ├── LedgerRepository.java
│   ├── AccountGroupRepository.java
│   ├── CustomerRepository.java
│   ├── DoctorRepository.java
│   ├── VendorRepository.java
│   ├── FinancialYearRepository.java
│   ├── BusinessSettingsRepository.java
│   ├── UserRepository.java
│   ├── AuditLogRepository.java
│   ├── SubscriptionRepository.java
│   ├── StockAdjustmentRepository.java
│   ├── GstReturnPeriodRepository.java
│   ├── ReconciliationRunRepository.java
│   ├── ReconciliationItemRepository.java
│   └── ComplianceReportExportRepository.java
│
├── entity                                     # JPA Entity POJOs (BigDecimal Precision)
│   ├── Product.java
│   ├── Batch.java
│   ├── Sale.java
│   ├── SaleItem.java
│   ├── SalesReturn.java
│   ├── Purchase.java
│   ├── PurchaseItem.java
│   ├── JournalEntry.java
│   ├── JournalLine.java
│   ├── Ledger.java
│   ├── AccountGroup.java
│   ├── Customer.java
│   ├── Doctor.java
│   ├── Vendor.java
│   ├── FinancialYear.java
│   ├── BusinessSettings.java
│   ├── User.java
│   ├── AuditLog.java
│   ├── Subscription.java
│   ├── StockAdjustment.java
│   ├── GstReturnPeriod.java
│   ├── ReconciliationRun.java
│   ├── ReconciliationItem.java
│   └── ComplianceReportExport.java
│
├── dto                                        # Strongly-Typed Data Transfer Objects
│   ├── request
│   │   ├── SaleBillRequest.java
│   │   ├── InwardPurchaseRequest.java
│   │   ├── ReturnItemRequest.java
│   │   └── ManualVoucherRequest.java
│   └── response
│       ├── BillReceiptDto.java
│       ├── FifoAllocationDto.java
│       ├── TrialBalanceDto.java
│       ├── Gstr1SummaryDto.java
│       └── ExpiryReportDto.java
│
├── mapper                                     # Entity <-> DTO Mappers
│   ├── SaleMapper.java
│   ├── PurchaseMapper.java
│   └── AccountingMapper.java
│
├── validation                                 # Business & Statutory Validation Rules
│   ├── GstinValidator.java                    # Format & state checksum validation
│   ├── ScheduleH1DoctorValidator.java         # Prescriber reg number rule
│   └── FiscalYearBoundaryValidator.java       # Open/Closed FY rule
│
├── exception                                  # Domain Exception Hierarchy
│   ├── ConcurrencyStockException.java         # Concurrency conflicts
│   ├── StatutoryExpiryException.java          # Expired drug dispensing block
│   ├── ScheduleH1ViolationException.java      # Missing prescriber details
│   ├── UnbalancedVoucherException.java        # Debits != Credits
│   └── FiscalPeriodSealedException.java       # Closed FY posting rejection
│
├── reporting                                  # JasperReports & PDF Generation
│   ├── JasperReportService.java               # Compiles and fills .jasper templates
│   ├── EscPosThermalPrinter.java              # Direct raw byte streaming to 80mm printers
│   ├── ExcelExportService.java                # Apache POI .xlsx generator
│   └── PdfExportService.java                  # Apache PDFBox report generator
│
└── ui                                         # JavaFX Custom UI Controls & Styles
    ├── controls
    │   ├── CurrencyTextField.java             # Auto-formatting Indian Rupees
    │   ├── FastSearchComboBox.java            # Keyboard typeahead dropdown
    │   └── ShortcutKeyBadge.java              # Visual F-key hotkey pill
    └── styles
        ├── modern-light.css                   # High-contrast day theme
        └── modern-dark.css                    # Low-glare night billing theme
```

---

### 3. DEPENDENCY INJECTION & COMPONENT LIFECYCLE
1. **Spring-Managed JavaFX Controllers:** Using FxWeaver (`net.rgielen:javafx-weaver-spring-boot-starter:1.3.0`), every JavaFX FXML controller is a first-class Spring `@Component`. Services, repositories, and configurations are cleanly `@Autowired` into controllers.
2. **SOLID Principles Enforcement:**
   - **Single Responsibility (SRP):** Controllers handle only UI events and input delegation; Services execute transactions; Repositories handle database I/O.
   - **Open/Closed (OCP):** Payment methods (`CashPaymentProcessor`, `UpiPaymentProcessor`, `CardPaymentProcessor`) implement a common `PaymentProcessor` interface.
   - **Liskov Substitution (LSP):** Standardized repository and service abstractions.
   - **Interface Segregation (ISP):** Distinct interfaces for billing, reporting, and audit logging.
   - **Dependency Inversion (DIP):** High-level services depend on repository interfaces, not concrete database connections.

---

### 4. MULTI-BRANCH SCALABILITY ARCHITECTURE
To support multi-branch pharmacies in future phases:
1. `branchId` column support in entities (`branchId VARCHAR(191) DEFAULT 'HQ'`).
2. Centralized or local sync database mode: Services communicate with local MariaDB instance with optional offline-first background synchronization to a regional database.

