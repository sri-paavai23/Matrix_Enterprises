# BUSINESS LOGIC & ALGORITHMIC SPECIFICATION
## Comprehensive Domain Rules for MATRIX AI Pharmacy ERP

---

### 1. INVENTORY ALLOCATION & CONCURRENCY CONTROL

#### A. Reliable FEFO/FIFO Batch Allocation Algorithm
When a pharmacist or cashier requests a quantity $Q_{\text{req}}$ of a medicine product $P$:
1. Query unexpired active batches for product $P$:
   $$\text{Batches} = \left\{ b \in \text{Batch} \mid b.\text{productId} = P.\text{id} \land b.\text{currentStock} > 0 \land b.\text{expiryDate} > \text{NOW}() \right\}$$
2. Sort strictly by earliest expiry date (FEFO - First Expiry, First Out), breaking ties with creation date (FIFO):
   $$\text{ORDER BY } b.\text{expiryDate ASC, } b.\text{createdAt ASC}$$
3. Iterate and allocate:
   $$\text{For each batch } b_i: \quad q_i = \min(b_i.\text{currentStock}, Q_{\text{rem}}), \quad Q_{\text{rem}} \leftarrow Q_{\text{rem}} - q_i$$
4. Statutory Rule: Expired batches ($b.\text{expiryDate} \le \text{NOW}()$) are strictly excluded.
5. If $\sum q_i < Q_{\text{req}}$, throw `InsufficientStockException`.

#### B. Concurrency-Safe Atomic Stock Deduction
Under multi-counter concurrent billing, two cashiers selling the same batch must never drive stock below zero.
The deduction is executed as an atomic conditional SQL statement within the active transaction:
```sql
UPDATE batch 
SET currentStock = currentStock - :qty, updatedAt = NOW() 
WHERE id = :batchId AND currentStock >= :qty;
```
- If affected row count $== 0$, the transaction rolls back immediately and throws:
  `ConcurrencyStockConflictException: Batch no longer has requested stock. Concurrent sale detected.`
- Enforced at database level by physical constraint: `CONSTRAINT chk_batch_stock CHECK (currentStock >= 0)`.

---

### 2. STATUTORY PHARMACY COMPLIANCE RULES

#### A. Drugs and Cosmetics Rules – Expiry Prohibition
- Under the Drugs & Cosmetics Act, 1940 and Rules, dispensing an expired medicine is a statutory offense.
- Before committing any sale, the service verifies:
  $$\text{if } (\text{batch}.\text{expiryDate} \le \text{LocalDate}.\text{now}()) \implies \text{ABORT TRANSACTION}$$

#### B. Schedule H1 Prescription Record Governance
- Products marked with `scheduleH1 == true` (e.g., 3rd/4th generation cephalosporins, carbapenems, fluoroquinolones, habit-forming drugs) mandate:
  1. Prescribing Doctor Name must be non-empty.
  2. Prescribing Doctor Medical Council Registration Number must be non-empty and valid.
  3. Patient Name and residential address must be recorded.
- If doctor details are missing, the sale is blocked:
  `ScheduleH1ComplianceException: Prescribing doctor name and registration number are mandatory for Schedule H1 drug.`
- Inspection Register (Form 35) must be generated on demand.

#### C. DPDP Act 2023 Patient Privacy Masking
- For non-administrative roles (`CASHIER`, `REVIEWER`), patient phone numbers and sensitive medical records are masked in historical lists and CA export papers:
  $$\text{Masked Phone} = \text{phone}[0..1] + \text{"******"} + \text{phone}[8..9]$$
- Full unmasked data is restricted strictly to authorized `ADMIN` sessions.

---

### 3. DOUBLE-ENTRY ACCOUNTING INVARIANTS

Every financial transaction must adhere to double-entry balancing:
$$\sum \text{Debits} = \sum \text{Credits} \quad (\Delta = 0.00)$$

#### A. POS Sale Voucher (`VoucherType: "Sales"`)
For an invoice with Grand Total $T$, Total Tax $X$, Round Off $R$, and Payment Mode $M$:
- **Net Sales Amount** = $T - R - X$
- **Total Cash/Bank Received** = $T$
- **Journal Lines:**
  1. **Debit:** Payment Mode Ledger (Cash / UPI / Bank) with amount $T$.
  2. **Credit:** Sales Account with amount $(T - R - X)$.
  3. **Credit:** Output GST Ledger with amount $X$.
  4. **Adjustment (if $R \ne 0$):**
     - If $R < 0$ (Round-down / discount to customer): **Debit** Round Off Ledger with $|R|$.
     - If $R > 0$ (Round-up): **Credit** Round Off Ledger with $R$.
- **Verification:**
  $$\text{Debits} = T + (|R| \text{ if } R < 0) = (T - R - X) + X + (R \text{ if } R > 0) + (|R| \text{ if } R < 0) = \text{Credits}$$

#### B. Inward Purchase Voucher (`VoucherType: "Purchase"`)
For vendor invoice with Total Amount $A$, Tax $X_p$, and Round Off $R_p$:
- **Debit:** Purchase Account with $(A - R_p - X_p)$
- **Debit:** Input GST Ledger with $X_p$
- **Debit/Credit:** Round Off Ledger with $R_p$
- **Credit:** Vendor Creditor Ledger with $A$

#### C. Sales Return Voucher (`VoucherType: "Sales Return"`)
For an approved refund amount $A_{\text{ref}}$:
- **Debit:** Sales Account with $A_{\text{ref}}$
- **Credit:** Original Payment Ledger (Cash / Bank) with $A_{\text{ref}}$
- Restores batch inventory proportionally and logs Stock Adjustment ("Addition").

#### D. Fiscal Year Boundary Enforcement
- Transactions cannot be posted to a closed fiscal year (`isClosed == true`).
- All ledger accounts used in a voucher must belong to the exact same `financialYearId` as the voucher.

---

### 4. GST COMPUTATION & RECONCILIATION ENGINE

#### A. Place of Supply (POS) & Tax Split Rules
Pharmacy State: **33 - Tamil Nadu** (`pharmacyGstin` prefix "33").
1. **Intra-State Supply:**
   $$\text{Counterparty State} == \text{"33"} \lor \text{Counterparty is Unregistered Walk-in}$$
   $$\text{CGST} = \text{Taxable Value} \times \frac{\text{Rate}}{2 \times 100}, \quad \text{SGST} = \text{Taxable Value} \times \frac{\text{Rate}}{2 \times 100}, \quad \text{IGST} = 0$$
2. **Inter-State Supply:**
   $$\text{Counterparty State} \ne \text{"33"}$$
   $$\text{CGST} = 0, \quad \text{SGST} = 0, \quad \text{IGST} = \text{Taxable Value} \times \frac{\text{Rate}}{100}$$

#### B. Multi-Rate Classification (No Hardcoding)
Applicable GST rates are dynamically determined by product classification:
- **0% (Nil-rated):** Contraceptives, human blood, specific life-saving serums.
- **5%:** Essential medicines, vaccines, oral rehydration salts (ORS), insulin.
- **12%:** General antibiotics, formulations, standard branded medicines, diagnostics.
- **18%:** Medicated shampoos, skin antiseptics, dietary supplements, fortified vitamins.
- **28%:** Specific cosmetic formulations and luxury personal care.

#### C. GSTR-2B Automated Purchase Reconciliation Logic
Matches book purchases against government portal GSTR-2B:
```
IF invoice found in Books AND Portal:
    IF |bookTaxable - portalTaxable| > 1.00:
        Status = "MISMATCHED_AMOUNT"
    ELSE IF |bookTax - portalTax| > 1.00:
        Status = "MISMATCHED_TAX"
    ELSE:
        Status = "MATCHED"
ELSE IF invoice in Books BUT NOT in Portal:
    Status = "MISSING_IN_PORTAL" (ITC at risk)
ELSE IF invoice in Portal BUT NOT in Books:
    Status = "MISSING_IN_BOOKS" (Unclaimed ITC)
```
- Immutability: SHA-256 hash of the uploaded GSTR-2B file is computed and compared against past runs to prevent duplicate import ingestion.

---

### 5. SALES RETURN CEILING & STOCK RESTORATION

1. **Refund Ceiling Protection:**
   $$\text{Max Allowed Refund} = \text{Original Sale Total} - \sum \text{Existing Sales Returns}$$
   $$\text{If } (\text{Requested Refund} > \text{Max Allowed Refund} + 0.01) \implies \text{REJECT}$$
2. **Proportional Stock Restoration Ratio:**
   $$R_{\text{refund}} = \frac{\text{Refund Amount}}{\text{Original Sale Total}}$$
   $$\text{Restored Quantity for Item } i = \text{round}(Q_i \times R_{\text{refund}})$$

---

### 6. CRYPTOGRAPHIC PIN AUTHENTICATION & LOCKOUT

1. **Salted Scrypt Key Derivation:**
   - 16-byte cryptographically random salt.
   - Cost parameters: $N = 16384, r = 8, p = 1$, key length = 64 bytes.
   - Format: `scrypt$<salt_hex>$<derived_key_hex>`
2. **Timing-Safe Verification:**
   - Constant-time memory comparison (`MessageDigest.isEqual`) prevents timing attack vulnerabilities.
3. **Sliding-Window Rate Limiting:**
   - Max 5 consecutive failed PIN entries within 15 minutes.
   - 6th attempt triggers 15-minute terminal lockout.

