# PRODUCTION DEPLOYMENT ROADMAP
**System:** Shree Velammal Pharmacy ERP  
**Target Deployment:** Retail Commercial Pharmacy Production  
**Execution Horizon:** Multi-Phase Transformation  

---

## Roadmap Phases & Milestones

```
Phase 0: Baseline Discovery & Audit  ───────────► COMPLETE
Phase 1: Architecture & Code Quality ──────────► ACTIVE
Phase 2: Authentication & Security Hardening ──► NEXT
Phase 3: POS & Counter Billing Precision
Phase 4: Inventory & Inward Stock Hardening
Phase 5: Accounting & Fiscal Year Integrity
Phase 6: GST Reporting & GSTR-2B Recon
Phase 7: Statutory H1 & Senior Care Pipeline
Phase 8: Automated Test Harness (CI/CD)
Phase 9: Production Deployment & Runbooks
```

---

## Detailed Milestone Objectives

### Phase 0: Project Discovery & Baseline Audit (COMPLETE)
- [x] Database discovery: Identified active MariaDB service on port 3306.
- [x] Prisma adapter resolution: Implemented `@prisma/adapter-mariadb` with connection pooling.
- [x] Resolved build blockers: Installed `react-is` and successfully built all 14 Next.js routes.
- [x] Generated discovery documentation (`PROJECT_AUDIT.md`, `MODULE_INVENTORY.md`, `TECHNICAL_DEBT.md`, `SECURITY_AUDIT.md`, `TEST_BASELINE.md`, `PRODUCTION_ROADMAP.md`).

### Phase 1: Application Architecture & Code Quality (CURRENT)
- [x] Formalize 5-tier architecture: Presentation, Application/Service, Domain Logic, Data Access, Database.
- [ ] Centralize schema validation using Zod (`src/lib/validation.ts`).
- [ ] Standardize API & Server Action response envelopes (`src/lib/types.ts`).
- [ ] Implement structured operational and audit logger (`src/lib/logger.ts`).
- [ ] Extract reusable accounting service helpers (`src/lib/services/accounting-service.ts`).
- [ ] Author `docs/ARCHITECTURE.md`.

### Phase 2: Authentication & Cybersecurity Hardening
- [ ] Replace mock PIN login with cryptographic hashing (`crypto.scryptSync` / `bcryptjs`).
- [ ] Enforce signed, HTTP-only, secure session cookies.
- [ ] Implement Next.js `middleware.ts` for route guarding.
- [ ] Remove default `ADMIN` fallback in `getCurrentUser()`.
- [ ] Enforce DPDP Act 2023 patient contact masking across all endpoints.

### Phase 3: POS & Counter Billing Hardening
- [ ] Enforce atomic inventory lock inside transactions to eliminate race conditions.
- [ ] Verify Schedule H1 mandatory Doctor Reg No gating.
- [ ] Unify tax calculation formulas between frontend preview and backend execution.
- [ ] Thermal receipt layout formatting verification.

### Phase 4: Inventory & Purchases Hardening
- [ ] Verify FEFO batch sorting across all search queries.
- [ ] Block billing of expired batches (`expiryDate < today`).
- [ ] Purchase invoice vendor ledger posting validation.
- [ ] Physical damage and expiry write-off accounting.

### Phase 5: Accounting & Fiscal Year Integrity
- [ ] Strict Debits = Credits voucher validation.
- [ ] Audit-lock verification: Hard error on closed FY posting attempts.
- [ ] Year-End Closing Wizard dry-run and balance transfer verification.

### Phase 6: GST Reporting & GSTR-2B Reconciliation
- [ ] GSTR-1 preparation data verification (Tables 4, 7, 9B, 12, 13).
- [ ] GSTR-3B ITC eligibility & reversal verification.
- [ ] GSTR-2B file import with SHA-256 duplicate prevention.

### Phase 7: Statutory H1 & Senior Care
- [ ] Schedule H1 Drug Inspector print export format verification.
- [ ] Senior Care recurring prescription pipeline verification.

### Phase 8: Automated Test Suites
- [ ] Automated integration test scripts for accounting, inventory, and GST math.
- [ ] Continuous integration verification via `npm run build`, `npm run lint`, and `tsc`.

### Phase 9: Deployment & Operations
- [ ] Automated MariaDB daily backup script (`scripts/backup-db.ps1`).
- [ ] Production process manager configuration (PM2 / Windows Service).
- [ ] Healthcheck endpoint (`/api/health`).

