# MATRIX AI PHARMACY ERP – LOCAL DEPLOYMENT GUIDE
## Windows Production Installation, Offline Configuration & Hardware Integration
### Pharmacy: Shree Velammal Pharmacy | Version: 1.0.0

---

## 1. System Requirements

### Hardware:
- **Processor:** Intel Core i3 / AMD Ryzen 3 (or higher).
- **RAM:** 4 GB minimum (8 GB recommended for heavy reporting).
- **Storage:** 2 GB available SSD/HDD storage.
- **Display Resolution:** 1280 x 800 minimum (1920 x 1080 recommended).
- **Peripherals:** 
  - Standard USB Barcode Scanner (HID Keyboard Wedge).
  - 80mm or 58mm ESC/POS Thermal Receipt Printer (USB, Serial, or LAN).

### Software & Operating System:
- **Operating System:** Windows 10 (64-bit), Windows 11 (64-bit), or Windows Server 2019/2022.
- **Java Runtime:** **NOT REQUIRED** (The application includes its own private, stripped OpenJDK runtime bundled inside `dist\MatrixAIPharmacyERP\runtime\`).
- **Node.js / Next.js:** **NOT REQUIRED** (Completely removed).
- **Web Browser:** **NOT REQUIRED** (Runs as a native desktop executable).
- **Internet Connection:** **NOT REQUIRED** (Operates 100% offline).

---

## 2. Deployment Package Contents

The production deployment package is located in `dist/MatrixAIPharmacyERP/`:
```
dist/MatrixAIPharmacyERP/
  ├── MatrixAIPharmacyERP.exe    <-- Native 64-bit Windows Executable launcher
  ├── MatrixAIPharmacyERP.ico    <-- Application icon
  ├── app/
  │   ├── matrix-pharmacy-erp-1.0.0.jar  <-- Spring Boot & JavaFX Desktop Core
  │   └── MatrixAIPharmacyERP.cfg        <-- JVM startup & memory configuration
  └── runtime/                   <-- Stripped, self-contained OpenJDK 17 LTS
```

---

## 3. Step-by-Step Clean Installation

### Step 3.1: Copy Deployment Files
Copy the deployment directory to the target workstation:
Recommended path: `C:\Program Files\MatrixAIPharmacyERP\` or `D:\MatrixAIPharmacyERP\`.

### Step 3.2: Run One-Click Installer
1. Right-click [`install-matrix-erp.bat`](file:///d:/inventory/install-matrix-erp.bat) in the application root directory.
2. Select **Run as administrator**.
3. The automated installer will:
   - Verify local MariaDB service status (and start it if stopped).
   - Create directories: `logs/` and `backups/`.
   - Create a desktop shortcut: `Matrix AI Pharmacy ERP.lnk` on the Desktop.
   - Create a Windows Start Menu program group under `Matrix AI`.
   - Initialize database health checks.

### Step 3.3: First Launch & Initial Login
1. Double-click the **Matrix AI Pharmacy ERP** shortcut on the Windows desktop.
2. The login screen appears within 2–3 seconds.
3. Default Administrative Credentials:
   - **Username:** `admin`
   - **Password:** `admin123`
4. The system opens directly into **POS Counter Billing (F2)**.

---

## 4. Automatic Application Startup (Optional)

To configure the application to launch automatically when the counter PC boots up:
1. Press `Win + R`, type `shell:startup`, and press Enter.
2. Copy the desktop shortcut `Matrix AI Pharmacy ERP.lnk` into the Startup folder.
3. The application will start in fullscreen mode upon Windows user login.

---

## 5. POS Hardware Integration

### 5.1 USB Barcode Scanner
- Standard USB barcode scanners operate in **HID Keyboard Wedge Mode**.
- No driver is required.
- Configure scanner suffix: Ensure the scanner sends an `Enter` (Carriage Return) suffix after scanning a barcode.
- When an item is scanned in POS, it automatically searches the product, resolves the earliest batch via FEFO, and inserts the item into the invoice grid.

### 5.2 80mm ESC/POS Thermal Receipt Printer
- Connect printer via USB or Network IP.
- Configure in `application.properties`:
  ```properties
  matrix.pharmacy.printer.thermal.paper-width-mm=80
  matrix.pharmacy.printer.thermal.port=USB
  ```
- Print operations generate standard ESC/POS hardware bytes sent directly to the printer spooler without triggering the Windows browser print dialog.

---

## 6. Logs & Diagnostics

All runtime events, database health statuses, user logins, and transactions are logged in:
- Main log file: [`logs/matrix-erp.log`](file:///d:/inventory/logs/matrix-erp.log)
- Automatic rotation: Rotates daily and compresses older logs (`.log.gz`) with 30-day retention.
- Viewing live logs in PowerShell:
  ```powershell
  Get-Content -Path logs\matrix-erp.log -Wait -Tail 50
  ```

