# CYBERSECURITY & REGULATORY COMPLIANCE AUDIT
**System:** Shree Velammal Pharmacy ERP  
**Audit Standard:** OWASP Top 10, DPDP Act 2023 (India), Drugs & Cosmetics Rules 1945  
**Audit Date:** 2026-11-04  

---

## 1. Executive Summary

As a pharmaceutical ERP handling clinical dispensing records, scheduled drug registries, financial books, and patient health data, the application must comply with rigorous security boundaries. This audit examines authentication robustness, authorization enforcement, sensitive data minimization (DPDP Act 2023), financial transaction tampering, and database resilience.

---

## 2. Threat Analysis & Vulnerability Findings

### Finding 1: Unauthenticated Administrative Access via Cookie Fallback (CRITICAL)
- **CWE**: CWE-306 (Missing Authentication for Critical Function)
- **Location**: `src/lib/permissions.ts:85-142` (`getCurrentUser()`)
- **Analysis**:
  When no session cookie was detected, `getCurrentUser()` returned:
  ```ts
  return { id: "default-admin", name: "Administrator", role: "ADMIN", isActive: true };
  ```
  This allowed anyone without credentials to perform administrative actions, alter financial years, adjust inventory, and view unmasked clinical records.
- **Remediation**:
  Remove the unauthenticated administrative fallback. In the absence of a verified session cookie, throw an `AuthenticationRequiredError` and redirect to `/login`.

### Finding 2: Mock Login Implementation (HIGH)
- **CWE**: CWE-287 (Improper Authentication)
- **Location**: `src/app/login/actions.ts`
- **Analysis**:
  `loginWithPin()` was a stub returning `{ success: true, role: "ADMIN" }` regardless of input.
- **Remediation**:
  Implement real database verification against the `user` table:
  1. Retrieve active user matching the supplied PIN or identifier.
  2. Verify PIN using cryptographic hash comparison (`crypto.scryptSync` or `bcryptjs`).
  3. Issue an HTTP-only, secure, SameSite session cookie with signed session data.
  4. Implement rate limiting: lock user after 5 consecutive failed attempts.

### Finding 3: Missing Route Guarding Middleware (HIGH)
- **CWE**: CWE-284 (Improper Access Control)
- **Analysis**:
  Next.js had no `middleware.ts`. Direct URL navigation to `/settings`, `/reports/ca-compliance`, or `/inventory` rendered the page shell before server actions were invoked.
- **Remediation**:
  Create `src/middleware.ts` to inspect requests and enforce authentication before page execution.

### Finding 4: Patient Personal Data Exposure under DPDP Act 2023 (MEDIUM)
- **CWE**: CWE-359 (Exposure of Private Personal Information)
- **Regulatory Standard**: Digital Personal Data Protection (DPDP) Act 2023 (India)
- **Analysis**:
  Under India's DPDP Act 2023, personal data such as patient phone numbers and home addresses must be minimized unless strictly required for a statutory inspection by a designated Drug Inspector.
- **Current State**:
  `maskSensitivePatientData()` was already designed in `src/lib/permissions.ts`, but needed consistent application across all customer APIs and list views.
- **Remediation**:
  Ensure all non-Admin and non-statutory-print views invoke `maskSensitivePatientData()` before returning data to the client.

### Finding 5: Database Injection & Parameterized Queries (PASSED / SECURE)
- **Analysis**:
  The application utilizes Prisma ORM 7 with parameterized query construction across all operations. No raw string interpolation into SQL queries was found.
- **Status**: **SECURE**.

---

## 3. Statutory Drug Regulatory Compliance (Schedule H1)

Under Rule 65 of the Drugs and Cosmetics Rules 1945, retail dispensing of Schedule H1 substances (e.g., third/fourth generation cephalosporins, fluoroquinolones, carbapenems, psychotropic agents) mandates:
1. Dispensing only against a valid prescription of a Registered Medical Practitioner (RMP).
2. Maintenance of a dedicated Schedule H1 Register in the prescribed statutory format.
3. Preservation of records for a minimum duration of **3 years**.
4. Recording the Patient's Name and Address, Prescriber's Name, Registration Number, and Address, Name and Quantity of the drug, Batch Number, and Date of dispensing.

### Evaluation:
- `src/app/pos/actions.ts` enforces that if any item in cart is `scheduleH1 === true`, the transaction fails without a valid `doctorId` or new doctor registration.
- `src/app/reports/ca-compliance/h1-actions.ts` generates a compliant inspection payload including Doctor Reg No, Patient Details, Batch No, and statutory warning notices.
- **Status**: **COMPLIANT**.

