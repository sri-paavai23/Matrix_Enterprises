# MATRIX AI PHARMACY ERP – BACKUP AND DISASTER RECOVERY GUIDE
## Cryptographic Integrity, Snapshot Architecture & Recovery Procedures
### Pharmacy: Shree Velammal Pharmacy | Version: 1.0.0

---

## 1. Disaster Recovery Overview

Matrix AI Pharmacy ERP features an enterprise-grade, offline-first backup and recovery engine designed to protect pharmacy financial and clinical data against hardware failure, accidental deletion, or ransomware corruption.

### Key Capabilities:
- **No Cloud Dependency:** Operates 100% locally on workstation storage or external USB drive.
- **Cryptographic SHA-256 Checksums:** Every backup file is accompanied by an SHA-256 hash manifest. Any file tampering or bad sector corruption is detected prior to restore.
- **Transactional Restoration:** Restores are wrapped in an atomic database transaction. If any constraint fails, the database automatically rolls back to its exact prior state.
- **Zero Data Loss:** Preserves all historical sales, batch stocks, distributor invoices, and general ledger postings.

---

## 2. Backup File Format & Schema

Backups are saved in the `backups/` directory (or configured USB drive path) with the format:
```
backups/pharmacy_db_backup_YYYY-MM-DD_HH-mm-ss.json
backups/pharmacy_db_backup_YYYY-MM-DD_HH-mm-ss.json.sha256
```

### JSON Snapshot Structure:
```json
{
  "metadata": {
    "version": "1.0.0",
    "timestamp": "2026-11-06T15:00:00",
    "pharmacyName": "SHREE VELAMMAL PHARMACY",
    "gstin": "33AAAAA0000A1Z5",
    "activeFiscalYear": "FY 2026-27",
    "recordCounts": {
      "products": 4500,
      "batches": 7820,
      "sales": 12430,
      "purchases": 840,
      "journalEntries": 13270
    }
  },
  "tables": {
    "products": [ ... ],
    "batches": [ ... ],
    "customers": [ ... ],
    "vendors": [ ... ],
    "sales": [ ... ],
    "saleItems": [ ... ],
    "purchases": [ ... ],
    "purchaseItems": [ ... ],
    "journalEntries": [ ... ],
    "ledgers": [ ... ],
    "users": [ ... ]
  }
}
```

---

## 3. Creating Backups

### Method 1: UI One-Click Backup (Recommended)
1. In the ERP desktop application, press **F12** or click **Backup & Disaster Rec** on the sidebar.
2. Click **Create Immediate Secure Backup**.
3. The application generates the snapshot, computes the SHA-256 hash, and logs:
   ```
   [INFO] Backup created successfully: pharmacy_db_backup_2026-11-06_15-00-00.json
          (SHA-256: 454454fb12b3d354cee5f676290c72a1c44910d6b8d675b0ce8ca447e2b60561)
   ```
4. A notification displays on screen: `Backup Successfully Completed`.

### Method 2: Native MariaDB SQL Dump (Nightly Automation)
A scheduled Windows task can execute a full raw SQL dump:
```bat
mysqldump -u root -padminsri123 --single-transaction --quick pharmacy_db > backups\nightly_dump_%date:~10,4%-%date:~4,2%-%date:~7,2%.sql
```

---

## 4. Verification and Integrity Validation

Before any restore can occur, the `BackupService` validates the backup file:
1. Calculates SHA-256 hash of the JSON content.
2. Compares with the recorded `.sha256` manifest.
3. If hashes match: `INTEGRITY VERIFIED (PASS)`.
4. If hashes do not match: `CORRUPTION DETECTED (RESTORE ABORTED)`.

---

## 5. Step-by-Step Disaster Recovery Procedure

### Scenario A: Accidental Record Deletion or Database Rollback
1. Log in as **ADMIN**.
2. Press **F12** > **Backup Management**.
3. Select the desired verified backup snapshot from the list.
4. Click **Restore Snapshot**.
5. Confirm the administrative prompt: `Restore database from snapshot?`.
6. The engine executes the restoration, updates all JPA entities, and refreshes the user session.

### Scenario B: Hard Drive Crash / New Windows PC Migration
1. Install MariaDB on the new PC following [`DATABASE_SETUP_GUIDE.md`](file:///d:/inventory/DATABASE_SETUP_GUIDE.md).
2. Copy the `MatrixAIPharmacyERP` folder and `backups/` folder from external USB drive to the new PC.
3. Run `install-matrix-erp.bat` to create desktop shortcuts and register the database.
4. Launch the application and select your latest backup snapshot to restore all data immediately.

