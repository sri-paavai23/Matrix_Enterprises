# MATRIX AI PHARMACY ERP – FILE REMOVAL PLAN
## Controlled Phased Deletion Plan for Legacy JavaScript & Next.js Architecture
### Date: November 6, 2026 | Application: Shree Velammal Pharmacy

---

## 1. Safety Principles & Execution Strategy

1. **Pre-Deletion Verification:** Prior to any file deletion, verify that:
   - All 28 automated Java tests are passing.
   - Database backups with SHA-256 manifests exist in `backups/`.
   - All legacy database schemas are preserved in `src/main/resources/db/migration/`.
2. **Selective Deletion:** Delete ONLY verified legacy files. Under NO circumstances delete `src/main/`, `src/test/`, `pom.xml`, `mvn*`, `dist/`, `backups/`, or `docs/`.
3. **Post-Deletion Verification:** Immediately compile and execute the complete Java test suite (`mvn clean test`) to confirm zero regressions.

---

## 2. Phased Deletion Execution Sequence

```mermaid
flowchart TD
    A["Pre-Deletion Safety Verification"] --> B["Step 1: Remove Heavy Caches (.next, node_modules)"]
    B --> C["Step 2: Remove Legacy Frontend (src/app, src/components)"]
    C --> D["Step 3: Remove Legacy Utilities (src/lib, src/middleware.ts)"]
    D --> E["Step 4: Remove Prisma Directory (prisma/)"]
    E --> F["Step 5: Remove Legacy Scripts & Scratch Files"]
    F --> G["Step 6: Remove Root JS/TS Configuration Files"]
    G --> H["Step 7: Compile & Execute Full Java Test Suite (mvn test)"]
```

---

## 3. Detailed File Deletion Manifest

### Step 1: Remove Build Caches & Node Modules (Heavy Caches)
- Directory: `.next/`
- Directory: `node_modules/`

### Step 2: Remove Legacy Next.js Frontend Code
- Directory: `src/app/` (all 50 files including `page.tsx`, `layout.tsx`, `globals.css`, `pos/`, `inventory/`, `accounting/`, `purchases/`, `returns/`, `reports/`, `settings/`, `login/`, `dashboard/`)
- Directory: `src/components/` (all 17 files including `Header.tsx`, `Sidebar.tsx`, `ui/*`)

### Step 3: Remove Legacy Utilities & Middleware
- Directory: `src/lib/` (all 10 files including `db.ts`, `auth.ts`, `permissions.ts`, `audit.ts`, `validation.ts`, `types.ts`, `services/*`)
- File: `src/middleware.ts`

### Step 4: Remove Legacy Prisma Files
- Directory: `prisma/` (including `schema.prisma`, `seed.ts`, `migrations/`)
  *(Note: All schema definitions and table constraints are permanently implemented in JPA entities and Flyway migrations in `src/main/resources/db/migration/`)*

### Step 5: Remove Legacy Scripts & Scratch Tools
- Directory: `scripts/` (`backup-database.ts`, `restore-database.ts`)
- Directory: `scratch/` (temporary inspection scripts)

### Step 6: Remove Root JavaScript, TypeScript & Tailwind Configs
- `.env` (Legacy Next.js env; database URL is maintained in `src/main/resources/application.properties`)
- `.eslintrc.json`
- `check-prisma.js`
- `components.json`
- `eslint.config.mjs`
- `next-env.d.ts`
- `next.config.mjs`
- `package.json`
- `package-lock.json`
- `postcss.config.mjs`
- `prisma.config.ts`
- `tailwind.config.ts`
- `tsconfig.json`
- `tsconfig.tsbuildinfo`

---

## 4. Protected Files & Directories (STRICTLY PRESERVED)

The following must **NEVER** be deleted:
- `src/main/` — All Java source code (`src/main/java`) and desktop resources (`src/main/resources`).
- `src/test/` — All JUnit 5 automated test suites (`src/test/java`).
- `pom.xml`, `mvn.cmd`, `mvnw.cmd`, `.tools/` — Maven build system.
- `dist/` — Standalone native Windows application (`dist/MatrixAIPharmacyERP/`).
- `backups/` — Production database snapshots and SHA-256 manifests.
- `docs/`, `*.md` — System architecture, compliance manuals, and user guides.
- `install-matrix-erp.bat`, `start-matrix-erp.bat`, `package-windows-exe.bat`, `run-desktop.ps1` — Desktop launcher scripts.

