# SYSTEM ARCHITECTURE & CODE QUALITY SPECIFICATION
**System:** Shree Velammal Pharmacy ERP  
**Architecture Pattern:** 5-Tier Layered Architecture with ACID Domain Boundary  
**Revision:** 2.0.0 (Production Architecture)  

---

## 1. Architectural Overview & Design Principles

Shree Velammal Pharmacy ERP is organized according to a strict **5-Tier Clean Architecture** model, decoupling user presentation, request orchestration, domain calculations, data access, and physical persistence.

```
┌─────────────────────────────────────────────────────────────┐
│ 1. PRESENTATION LAYER (React 19 / Next.js Server & Client)   │
│    - Next.js Pages & Layouts (RSC)                          │
│    - Interactive Client Modules (POS, Counter, Inventory)   │
│    - UI Primitives (Shadcn / Radix / Tailwind CSS)          │
└──────────────────────────────┬──────────────────────────────┘
                               │ User Interactions / Form Submissions
┌──────────────────────────────▼──────────────────────────────┐
│ 2. APPLICATION / SERVICE LAYER (Server Actions & Middlewares)│
│    - Authentication & RBAC Guard (`src/lib/permissions.ts`) │
│    - Centralized Zod Validation (`src/lib/validation.ts`)   │
│    - Standard Action Result Envelopes (`src/lib/types.ts`)  │
│    - Route Guard Middleware (`src/middleware.ts`)           │
└──────────────────────────────┬──────────────────────────────┘
                               │ Validated DTOs & Session Context
┌──────────────────────────────▼──────────────────────────────┐
│ 3. DOMAIN & BUSINESS LOGIC LAYER                            │
│    - Schedule H1 Statutory Compliance Checker               │
│    - Double-Entry Voucher Engine (Debits == Credits)        │
│    - GST Tax Calculator (Inclusive / Exclusive / HSN)       │
│    - FEFO Batch Allocation & Expiry Status Engine           │
│    - GSTR-2B 5-Way Reconciliation Algorithm                 │
│    - Fiscal Year Boundary & Period Closure Validator        │
└──────────────────────────────┬──────────────────────────────┘
                               │ Domain Entities & Transaction Scope
┌──────────────────────────────▼──────────────────────────────┐
│ 4. DATA ACCESS LAYER (DAL)                                   │
│    - Prisma ORM 7 (`@prisma/client`)                        │
│    - MariaDB Driver Adapter (`@prisma/adapter-mariadb`)     │
│    - Connection Pool (`mariadb.createPool()`)               │
│    - Atomic ACID Transactions (`prisma.$transaction`)       │
└──────────────────────────────┬──────────────────────────────┘
                               │ Parameterized SQL Queries
┌──────────────────────────────▼──────────────────────────────┐
│ 5. DATABASE LAYER                                            │
│    - MariaDB 12.3 Engine (`localhost:3306`)                 │
│    - Database: `pharmacy_db` (21 Normalized Tables)         │
│    - UTF-8 Unicode / InnoDB ACID Engine                     │
└─────────────────────────────────────────────────────────────┘
```

---

## 2. Layer Responsibilities & Isolation Rules

### 2.1 Presentation Layer (`src/app/`, `src/components/`)
- **Role**: Renders UI state, handles user keyboard/mouse events, displays validation feedback, and triggers Server Actions.
- **Rules**:
  - Client components must **never** import `prisma` or execute direct SQL.
  - Client components must never contain hardcoded tax formulas that deviate from domain services.
  - All clinical displays must enforce DPDP Act 2023 patient contact masking unless rendered under statutory Drug Inspector inspection print mode.

### 2.2 Application & Service Layer (`src/lib/services/`, Server Actions)
- **Role**: Entry point for all mutations and queries.
- **Rules**:
  - Enforces `requirePermission(permission)` before executing any action.
  - Enforces `validatePayload(Schema, input)` via Zod before invoking domain logic.
  - Wraps mutations in try/catch and returns structured `ActionResult<T>` or throws domain errors.
  - Emits structured audit logs via `src/lib/logger.ts`.

### 2.3 Domain & Business Logic Layer (`src/lib/services/accounting-service.ts`, `gst-utils.ts`, `h1-actions.ts`)
- **Role**: Pure business calculations and statutory compliance rules.
- **Rules**:
  - Independent of UI rendering.
  - Operates on strongly typed domain models.
  - Enforces non-negotiable statutory rules:
    1. Schedule H1 medicines require Doctor Reg No.
    2. Total Debits must equal Total Credits on vouchers.
    3. Closed financial years prohibit backdated entries.
    4. Stock cannot decrement below zero.

### 2.4 Data Access Layer (`src/lib/db.ts`, Prisma Client)
- **Role**: Database connectivity, query execution, connection pooling, and transaction orchestration.
- **Rules**:
  - Multi-table mutations must execute inside `prisma.$transaction`.
  - Normalizes `DATABASE_URL` protocols (`mysql://` ➔ `mariadb://`).
  - Ensures connection pool resilience under concurrent load.

### 2.5 Database Layer (MariaDB 12.3)
- **Role**: Persistent transactional storage with referential integrity.
- **Rules**:
  - InnoDB tables with foreign key constraints.
  - Indexes on all foreign keys, lookup codes (HSN, batch number), and composite dates.

---

## 3. Standardized Error Handling & Result Envelopes

All Server Actions adhere to the standardized response envelope defined in `src/lib/types.ts`:

```ts
// Success Response
{
  success: true,
  data: { ... },
  message: "Invoice created successfully",
  timestamp: "2026-11-04T12:00:00.000Z"
}

// Failure Response
{
  success: false,
  error: "Statutory Schedule H1 Violation: Prescribing doctor registration number is mandatory.",
  code: "SCHEDULE_H1_VIOLATION",
  timestamp: "2026-11-04T12:00:00.000Z"
}
```

---

## 4. Verification & Build Health

The architecture has been verified against the production toolchain:
- **TypeScript Strict Mode**: Zero compilation errors (`npx tsc --noEmit`).
- **Webpack Optimization**: Zero build-time failures (`npm run build`).
- **All 14 Routes Server-Rendered On-Demand**:
  - `/` (Home)
  - `/dashboard`
  - `/pos`
  - `/counter-sale`
  - `/inventory`
  - `/purchases`
  - `/history`
  - `/returns`
  - `/customers`
  - `/senior-care`
  - `/accounting/masters`
  - `/reports`
  - `/reports/ca-compliance`
  - `/settings`

