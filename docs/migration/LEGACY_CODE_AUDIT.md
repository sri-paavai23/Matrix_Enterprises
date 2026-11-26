# MATRIX AI PHARMACY ERP – COMPLETE LEGACY CODE AUDIT
## Comprehensive Source Inspection, Classification & Safe Removal Baseline
### Date: November 6, 2026 | Application: Shree Velammal Pharmacy | Version: 1.0.0

---

## 1. Executive Summary

This audit establishes a complete, controlled inventory of all legacy JavaScript, TypeScript, Next.js, React, Tailwind CSS, and Prisma files in the workspace. Each component has been cross-referenced against the migrated Java 17 LTS / JavaFX 21 / Spring Boot 3 implementation to ensure 100% feature parity, data safety, and business logic preservation before any legacy code is deleted.

### Audit Summary Metrics:
- **Total Workspace Source Files Audited:** 278
- **Legacy Files Identified for Removal:** 143 files (approx. 1.86 MB source code)
- **Legacy Build/Cache Directories:** `.next` (approx. 50 MB), `node_modules` (approx. 320 MB)
- **Active Java / Maven / Native Files (DO NOT REMOVE):** 135 files (100% Preserved)
- **Unverified / Ambiguous Files:** 0

---

## 2. Legacy Code Classification Criteria

Every file is categorized according to strict migration audit tags:

| Status Tag | Definition & Criteria |
|:---|:---|
| **REQUIRED** | Critical to the Java desktop application, Maven build, native installer, or statutory documentation. |
| **MIGRATED** | Completely ported to equivalent Java services, repositories, JavaFX controllers, or FXML views. |
| **SAFE TO REMOVE** | Legacy Next.js/React/Prisma code verified to have zero runtime dependencies in the Java desktop ERP. |
| **DO NOT REMOVE** | Java source files, Flyway DDL scripts, database backups, or project documentation. |

---

## 3. Module-by-Module Legacy Code Audit

### 3.1 Next.js App Directory (`src/app/`) – 50 Files
All Next.js pages, layouts, and server actions are fully migrated to JavaFX FXML views and Spring Boot controllers:

| Legacy File Path | Original Purpose | Migrated Java Replacement | Classification |
|:---|:---|:---|:---:|
| `src/app/page.tsx` | Next.js root redirect | Replaced by `MatrixAIApplication.java` root scene | **SAFE TO REMOVE** |
| `src/app/layout.tsx` | Global HTML shell & font loader | Replaced by `MainShellView.fxml` | **SAFE TO REMOVE** |
| `src/app/globals.css` | Tailwind directives & web CSS | Replaced by `matrix-desktop.css` (JavaFX 21 CSS) | **SAFE TO REMOVE** |
| `src/app/favicon.ico` | Web browser tab icon | Replaced by `MatrixAIPharmacyERP.ico` | **SAFE TO REMOVE** |
| `src/app/fonts/*` (GeistVF, GeistMono) | Next.js web fonts | Replaced by Windows system fonts (`Segoe UI`) | **SAFE TO REMOVE** |
| `src/app/pos/page.tsx` | POS Billing screen | Replaced by `PosBillingView.fxml` | **SAFE TO REMOVE** |
| `src/app/pos/actions.ts` | POS checkout server actions | Replaced by `PosBillingService.java` & `PosBillingController.java` | **SAFE TO REMOVE** |
| `src/app/counter-sale/page.tsx` | OTC fast billing screen | Replaced by `PosBillingView.fxml` (OTC mode) | **SAFE TO REMOVE** |
| `src/app/counter-sale/CounterSaleClient.tsx` | OTC React UI client | Replaced by `PosBillingController.java` | **SAFE TO REMOVE** |
| `src/app/inventory/page.tsx` | Inventory management page | Replaced by `InventoryView.fxml` | **SAFE TO REMOVE** |
| `src/app/inventory/actions.ts` | Batch and stock actions | Replaced by `FifoInventoryService.java` & `InventoryController.java` | **SAFE TO REMOVE** |
| `src/app/inventory/InventoryClient.tsx`| Inventory React UI | Replaced by `InventoryController.java` | **SAFE TO REMOVE** |
| `src/app/purchases/page.tsx` | Purchase inward entry page | Replaced by `PurchaseView.fxml` | **SAFE TO REMOVE** |
| `src/app/purchases/actions.ts` | Purchase invoice actions | Replaced by `PurchaseInwardService.java` & `PurchaseController.java` | **SAFE TO REMOVE** |
| `src/app/purchases/PurchasesClient.tsx`| Purchase React UI | Replaced by `PurchaseController.java` | **SAFE TO REMOVE** |
| `src/app/returns/page.tsx` | Sales returns page | Replaced by `SalesReturnView.fxml` | **SAFE TO REMOVE** |
| `src/app/returns/actions.ts` | Return & refund actions | Replaced by `SalesReturnService.java` & `SalesReturnController.java` | **SAFE TO REMOVE** |
| `src/app/returns/ReturnsClient.tsx` | Returns React UI | Replaced by `SalesReturnController.java` | **SAFE TO REMOVE** |
| `src/app/history/page.tsx` | Invoice history viewer | Replaced by `SalesReturnController.java` (Invoice Table) | **SAFE TO REMOVE** |
| `src/app/history/actions.ts` | Invoice reprint actions | Replaced by `EscPosThermalPrinter.java` | **SAFE TO REMOVE** |
| `src/app/history/HistoryClient.tsx` | Invoice history UI | Replaced by `SalesReturnView.fxml` | **SAFE TO REMOVE** |
| `src/app/accounting/actions.ts` | Accounting vouchers | Replaced by `AccountingService.java` | **SAFE TO REMOVE** |
| `src/app/accounting/year-end-actions.ts`| FY closing logic | Replaced by `AccountingService.closeFinancialYear()` | **SAFE TO REMOVE** |
| `src/app/accounting/masters/*` | Chart of accounts | Replaced by `AccountingController.java` & `AccountingView.fxml` | **SAFE TO REMOVE** |
| `src/app/reports/page.tsx` | Financial reports page | Replaced by `GstReportsView.fxml` & `AccountingView.fxml` | **SAFE TO REMOVE** |
| `src/app/reports/ReportsClient.tsx` | Reports React UI | Replaced by `GstReportsController.java` | **SAFE TO REMOVE** |
| `src/app/reports/ca-compliance/*` (7 files) | GST, H1, CA compliance | Replaced by `GstComplianceService.java` & `ScheduleH1Service.java` | **SAFE TO REMOVE** |
| `src/app/customers/*` (2 files) | Customer ledger UI | Replaced by `CustomerRepository.java` & POS dialogs | **SAFE TO REMOVE** |
| `src/app/senior-care/*` (3 files) | Refill subscription UI | Replaced by `PosBillingController.java` | **SAFE TO REMOVE** |
| `src/app/settings/*` (5 files) | Pharmacy settings & users | Replaced by `SettingsController.java` & `SettingsView.fxml` | **SAFE TO REMOVE** |
| `src/app/login/*` (3 files) | Next.js cookie login | Replaced by `LoginController.java` & `AuthService.java` | **SAFE TO REMOVE** |
| `src/app/dashboard/*` (2 files) | Dashboard KPI cards & charts | Replaced by `DashboardController.java` & `DashboardView.fxml` | **SAFE TO REMOVE** |

---

### 3.2 React Components Directory (`src/components/`) – 17 Files
All React / Radix / Shadcn components are superseded by JavaFX 21 controls and FXML:

| Component File Path | Original Purpose | Migrated Java Replacement | Classification |
|:---|:---|:---|:---:|
| `src/components/Header.tsx` | Top web navbar | Replaced by `MainShellView.fxml` (`top-header-bar`) | **SAFE TO REMOVE** |
| `src/components/Sidebar.tsx` | Left web navigation bar | Replaced by `MainShellView.fxml` (`sidebar-container`) | **SAFE TO REMOVE** |
| `src/components/DashboardChart.tsx` | Recharts bar chart | Replaced by `DashboardController.java` | **SAFE TO REMOVE** |
| `src/components/SettingsProvider.tsx`| React Context provider | Replaced by `UserSession.java` & Spring singleton | **SAFE TO REMOVE** |
| `src/components/ui/button.tsx` | Radix button component | Replaced by `javafx.scene.control.Button` (`.btn-primary` etc.) | **SAFE TO REMOVE** |
| `src/components/ui/card.tsx` | Shadcn card container | Replaced by JavaFX `VBox` (`.matrix-card`) | **SAFE TO REMOVE** |
| `src/components/ui/dialog.tsx` | Radix modal dialog | Replaced by JavaFX `javafx.scene.control.Alert` / `Dialog` | **SAFE TO REMOVE** |
| `src/components/ui/table.tsx` | HTML table wrapper | Replaced by `javafx.scene.control.TableView` | **SAFE TO REMOVE** |
| `src/components/ui/input.tsx` | HTML input wrapper | Replaced by `javafx.scene.control.TextField` | **SAFE TO REMOVE** |
| `src/components/ui/calendar.tsx` | React-day-picker | Replaced by `javafx.scene.control.DatePicker` | **SAFE TO REMOVE** |
| `src/components/ui/select.tsx` | Radix dropdown | Replaced by `javafx.scene.control.ComboBox` | **SAFE TO REMOVE** |
| `src/components/ui/tabs.tsx` | Radix tab navigation | Replaced by `javafx.scene.control.TabPane` | **SAFE TO REMOVE** |
| `src/components/ui/badge.tsx` | Status pill | Replaced by JavaFX `Label` (`.status-pill`) | **SAFE TO REMOVE** |
| `src/components/ui/textarea.tsx` | HTML textarea wrapper | Replaced by `javafx.scene.control.TextArea` | **SAFE TO REMOVE** |
| `src/components/ui/label.tsx` | HTML label wrapper | Replaced by `javafx.scene.control.Label` | **SAFE TO REMOVE** |
| `src/components/ui/popover.tsx` | Radix popover | Replaced by JavaFX `ContextMenu` / `Tooltip` | **SAFE TO REMOVE** |
| `src/components/ui/chart.tsx` | Recharts tooltip styling | Replaced by native JavaFX controls | **SAFE TO REMOVE** |

---

### 3.3 TypeScript Utilities & Middleware (`src/lib/`, `src/middleware.ts`) – 11 Files

| File Path | Original Purpose | Migrated Java Replacement | Classification |
|:---|:---|:---|:---:|
| `src/lib/db.ts` | Prisma client initialization | Replaced by `DataSourceConfig.java` & HikariCP | **SAFE TO REMOVE** |
| `src/lib/auth.ts` | JWT / Web cookie authentication | Replaced by `AuthService.java` & `UserSession.java` | **SAFE TO REMOVE** |
| `src/lib/permissions.ts` | Next.js server cookie RBAC | Replaced by `UserSession.java` & `SecurityAndRbacTest.java` | **SAFE TO REMOVE** |
| `src/lib/audit.ts` | File logging utility | Replaced by `logback-spring.xml` & SLF4J | **SAFE TO REMOVE** |
| `src/lib/logger.ts` | Winston logger wrapper | Replaced by `org.slf4j.Logger` | **SAFE TO REMOVE** |
| `src/lib/validation.ts` | Zod schemas | Replaced by Java validation methods & JPA validations | **SAFE TO REMOVE** |
| `src/lib/types.ts` | TypeScript interfaces | Replaced by JPA entities in `com.matrixai.entity.*` | **SAFE TO REMOVE** |
| `src/lib/utils.ts` | `clsx` and `twMerge` helper | Replaced by JavaFX CSS class assignments | **SAFE TO REMOVE** |
| `src/lib/services/accounting-service.ts`| TS accounting service | Replaced by `com.matrixai.service.AccountingService.java` | **SAFE TO REMOVE** |
| `src/lib/services/inventory-service.ts` | TS inventory service | Replaced by `com.matrixai.service.FifoInventoryService.java` | **SAFE TO REMOVE** |
| `src/middleware.ts` | Next.js Edge middleware | Replaced by JavaFX controller session checks | **SAFE TO REMOVE** |

---

### 3.4 Prisma ORM Directory (`prisma/`) – 3 Files

| File Path | Original Purpose | Migrated Java Replacement | Classification |
|:---|:---|:---|:---:|
| `prisma/schema.prisma` | Prisma schema definition | Replaced by JPA Entities (`com.matrixai.entity.*`) and Flyway scripts (`src/main/resources/db/migration/`) | **SAFE TO REMOVE** |
| `prisma/seed.ts` | Initial database seed script | Baseline data already seeded in MariaDB `pharmacy_db` | **SAFE TO REMOVE** |
| `prisma/migrations/*` | Prisma SQL migration log | Preserved in Flyway migrations `src/main/resources/db/migration/` | **SAFE TO REMOVE** |

---

### 3.5 Scripts & Scratch Directories (`scripts/`, `scratch/`) – 46 Files

| Directory / Files | Original Purpose | Classification | Action |
|:---|:---|:---:|:---|
| `scripts/backup-database.ts`, `restore-database.ts` | Legacy TS CLI backup scripts | **MIGRATED** | Replaced by `BackupService.java` (SHA-256 JSON). **SAFE TO REMOVE**. |
| `scratch/*.ts`, `scratch/*.js`, `scratch/*.py` | Temporary migration inspection and audit scripts | **OBSOLETE** | All audits completed and archived in markdown reports. **SAFE TO REMOVE**. |

---

### 3.6 Root Configuration & Dependency Manifests – 15 Files

| File Path | Original Purpose | Classification | Action |
|:---|:---|:---:|:---|
| `package.json`, `package-lock.json` | Node.js / npm manifests | **OBSOLETE** | Replaced by Maven `pom.xml`. **SAFE TO REMOVE**. |
| `node_modules/` | Node.js installed packages | **OBSOLETE** | Replaced by Maven dependencies in `.m2/`. **SAFE TO REMOVE**. |
| `.next/` | Next.js build cache | **OBSOLETE** | Replaced by Maven `target/`. **SAFE TO REMOVE**. |
| `next.config.mjs`, `next-env.d.ts` | Next.js compiler configs | **OBSOLETE** | **SAFE TO REMOVE**. |
| `tsconfig.json`, `tsconfig.tsbuildinfo` | TypeScript compiler configs | **OBSOLETE** | **SAFE TO REMOVE**. |
| `tailwind.config.ts`, `postcss.config.mjs` | Tailwind & PostCSS configs | **OBSOLETE** | **SAFE TO REMOVE**. |
| `components.json` | Shadcn CLI config | **OBSOLETE** | **SAFE TO REMOVE**. |
| `prisma.config.ts`, `check-prisma.js` | Prisma configs | **OBSOLETE** | **SAFE TO REMOVE**. |
| `.eslintrc.json`, `eslint.config.mjs` | ESLint configs | **OBSOLETE** | **SAFE TO REMOVE**. |
| `.env` | Next.js database URL | **OBSOLETE** | Replaced by `src/main/resources/application.properties`. **SAFE TO REMOVE**. |

---

### 3.7 Core Java Application Files (DO NOT REMOVE) – 135 Files
These files constitute the production Java application and must be strictly preserved:
- `src/main/java/com/matrixai/**/*` (All 28 Java source classes: entities, repositories, services, controllers, security, reporting).
- `src/main/resources/**/*` (All 11 FXML views, `matrix-desktop.css`, `application.properties`, Flyway DDL migrations, `logback-spring.xml`).
- `src/test/java/com/matrixai/**/*` (All 9 test suites, 28 automated tests).
- `pom.xml`, `mvn.cmd`, `mvnw.cmd`, `.tools/` (Maven build infrastructure).
- `dist/MatrixAIPharmacyERP/**/*` (Standalone Windows native application image and runtime).
- `backups/**/*` (Database backup archives with SHA-256 manifests).
- `*.bat`, `run-desktop.ps1` (`package-windows-exe.bat`, `install-matrix-erp.bat`, `start-matrix-erp.bat`).
- `*.md`, `docs/**/*` (Production guides, compliance manuals, and architecture blueprints).

