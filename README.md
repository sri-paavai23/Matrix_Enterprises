# MATRIX AI PHARMACY ERP – ENTERPRISE DESKTOP SYSTEM
## High-Performance, Offline-First Pharmacy Management System
### Pharmacy: Shree Velammal Pharmacy | Drug Licenses: 20B/TN-CBE-10293, 21B/TN-CBE-10294 | GSTIN: 33AAAAA0000A1Z5

---

## 1. Project Overview

Matrix AI Pharmacy ERP is a professional, native desktop application built for Indian retail pharmacies. The system is completely migrated from a legacy Next.js web application to a robust, conventional **Java 17 LTS / JavaFX 21 / Spring Boot 3 / MariaDB** architecture.

### Key Architectural Pillars:
- **Zero Web Dependencies:** No Node.js, Next.js, React, or browser required.
- **100% Offline-First:** Operates continuously at counter checkouts without internet connectivity.
- **Hardware-Accelerated UI:** JavaFX 21 desktop interface with dark modern theme and mouse-free keyboard billing.
- **Strict Financial Integrity:** Pure `BigDecimal` monetary math (Scale 2, `HALF_UP`), Double-Entry General Ledger, real-time Trial Balance, and statutory GST compliance (GSTR-1, GSTR-3B).
- **Statutory Compliance:** Mandatory Schedule H1 drug register tracking, FEFO batch allocation, and DPDP Act 2023 patient data minimization.
- **No AI / Cloud Dependency:** Clean, deterministic, conventional software engineering without Groq, Whisper, or LLMs.

---

## 2. Technology Stack

| Layer | Technology | Version | Purpose |
|:---|:---|:---:|:---|
| **Language** | Java (OpenJDK LTS) | 17 / 21 | Core platform and business execution |
| **User Interface** | JavaFX | 21.0.2 | Hardware-accelerated desktop UI (FXML & CSS) |
| **Framework** | Spring Boot | 3.3.4 | Dependency injection, application lifecycle, services |
| **Persistence** | Spring Data JPA / Hibernate | 6.5.x | ORM, type-safe repositories, transaction management |
| **Connection Pool** | HikariCP | 5.1.0 | High-performance MariaDB connection pooling |
| **Database** | MariaDB | 10.11 / 11.4 | Relational database (ACID compliant, InnoDB) |
| **Database Migrations** | Flyway | 10.10.0 | Versioned, zero-downtime database DDL management |
| **Security** | Spring Security Crypto | 6.3.3 | BCrypt password hashing, RBAC session control |
| **Build & Packaging** | Apache Maven & jpackage | 3.9.6 / JDK 17 | Fat JAR & standalone native Windows application |

---

## 3. Project Directory Structure

```
matrix-pharmacy-erp/
│
├── pom.xml                                 # Maven build configuration
├── README.md                               # Project overview and instructions
├── mvnw.cmd / mvn.cmd                      # Maven wrapper scripts
├── start-matrix-erp.bat                    # Workstation quick-start launcher
├── install-matrix-erp.bat                  # One-click Windows desktop installer
├── package-windows-exe.bat                 # jpackage native EXE builder
│
├── src/
│   ├── main/
│   │   ├── java/com/matrixai/              # Production Java source code
│   │   │   ├── MatrixAIApplication.java    # Application entry point (Spring Boot + JavaFX)
│   │   │   ├── config/                     # DataSource & HikariCP configuration
│   │   │   ├── controller/                 # JavaFX UI controllers (MainShell, POS, etc.)
│   │   │   ├── entity/                     # JPA Hibernate entities (Product, Batch, Sale...)
│   │   │   ├── repository/                 # Spring Data JPA repositories
│   │   │   ├── security/                   # UserSession, AuthService, RBAC, BCrypt
│   │   │   └── service/                    # Business services (FIFO, GST, Accounting...)
│   │   └── resources/
│   │       ├── application.properties      # Production database & application settings
│   │       ├── logback-spring.xml          # Rolling file logging configuration
│   │       ├── db/migration/               # Flyway SQL migration scripts
│   │       ├── styles/matrix-desktop.css   # JavaFX 21 compliant CSS stylesheet
│   │       └── views/                      # JavaFX FXML screen layouts (11 views)
│   └── test/
│       └── java/com/matrixai/              # Automated JUnit 5 test suites (28 tests)
│
├── dist/                                   # Standalone Windows native application
│   └── MatrixAIPharmacyERP/
│       ├── MatrixAIPharmacyERP.exe         # Native Windows executable
│       ├── app/                            # Application fat JAR
│       └── runtime/                        # Bundled private OpenJDK runtime
│
├── backups/                                # Automated JSON snapshots & SHA-256 manifests
├── logs/                                   # Rolling application logs (matrix-erp.log)
│
└── docs/                                   # Comprehensive documentation suite
    ├── architecture/                       # System architecture blueprints & DB guides
    ├── manuals/                            # User manual, admin guide, testing report
    └── migration/                          # Legacy audit, traceability map, roadmap
```

---

## 4. Building and Running

### 4.1 Running All Automated Tests
To execute all 28 unit, integration, UI CSS audit, and benchmark tests:
```powershell
.\mvnw.cmd test
```

### 4.2 Packaging Application Fat JAR
To compile and package the standalone executable Spring Boot JAR:
```powershell
.\mvnw.cmd package -DskipTests
```
The output JAR is generated at `target/matrix-pharmacy-erp-1.0.0.jar`.

### 4.3 Launching the Desktop Application
To launch the application from the project root:
```bat
start-matrix-erp.bat
```

### 4.4 Installing Native Windows Desktop App
To install the standalone application with Desktop and Start Menu shortcuts:
Right-click `install-matrix-erp.bat` and select **Run as administrator**.

---

## 5. Counter Keyboard Shortcuts

| Shortcut | Module / Screen | Action |
|:---:|:---|:---|
| **F1** | Dashboard | KPI overview, day totals, upcoming expiries |
| **F2** | POS Billing | Primary counter billing and FEFO stock selection |
| **F3** | Counter Sale | Quick OTC (Over-The-Counter) cash billing |
| **F4** | Inventory | Medicine stock, batch expiry search, rack location |
| **F5** | Purchases | Inward distributor purchase invoices and batch arrival |
| **F6** | Sales Returns | Customer returns, refund notes, Credit Notes (CDN) |
| **F7** | Invoices | Historical bill viewer and duplicate receipt reprint |
| **F8** | Accounting | Double-Entry General Ledger and Trial Balance |
| **F9** | GST Compliance | GSTR-1, GSTR-3B, Table 12 HSN tax summaries |
| **F10** | Schedule H1 | Mandatory Schedule H1 statutory drug register |
| **F11** | Settings | Pharmacy details, license numbers, user management |
| **F12** | Backup | Instant encrypted JSON snapshot creation |
| **Esc** | Lock Session | Instantly lock screen for security |
| **Enter**| Pay & Print | Finalize invoice and dispatch ESC/POS thermal command |

---

## 6. Documentation Suite

- **User Operating Guide:** [`docs/manuals/USER_MANUAL.md`](file:///d:/inventory/docs/manuals/USER_MANUAL.md)
- **Administrator Guide:** [`docs/manuals/ADMINISTRATOR_MANUAL.md`](file:///d:/inventory/docs/manuals/ADMINISTRATOR_MANUAL.md)
- **Deployment & Hardware Guide:** [`docs/manuals/DEPLOYMENT_GUIDE.md`](file:///d:/inventory/docs/manuals/DEPLOYMENT_GUIDE.md)
- **Comprehensive Testing Report:** [`docs/manuals/TESTING_REPORT.md`](file:///d:/inventory/docs/manuals/TESTING_REPORT.md)
- **Database Setup Guide:** [`docs/architecture/DATABASE_SETUP_GUIDE.md`](file:///d:/inventory/docs/architecture/DATABASE_SETUP_GUIDE.md)
- **Backup & Disaster Recovery Guide:** [`docs/architecture/BACKUP_AND_RESTORE_GUIDE.md`](file:///d:/inventory/docs/architecture/BACKUP_AND_RESTORE_GUIDE.md)
- **Legacy Code Audit:** [`docs/migration/LEGACY_CODE_AUDIT.md`](file:///d:/inventory/docs/migration/LEGACY_CODE_AUDIT.md)
- **Migration Traceability Map:** [`docs/migration/MIGRATION_DEPENDENCY_MAP.md`](file:///d:/inventory/docs/migration/MIGRATION_DEPENDENCY_MAP.md)
# Matrix_Enterprises
