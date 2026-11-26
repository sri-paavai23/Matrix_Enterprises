-- ==============================================================================
-- MATRIX PHARMACY ERP - V1.0.3 MIGRATION
-- 1. Remove Sale Rate (sellingPrice) column completely from database
-- 2. Create dedicated counter_sales and counter_sale_items tables
-- 3. Create master data tables: marketer_master, manufacturer_master, product_type_master
-- ==============================================================================

-- 1. Remove sellingPrice column from batch
ALTER TABLE `batch` DROP COLUMN `sellingPrice`;

-- 2. Dedicated Counter Sales table (completely isolated from regular sales)
CREATE TABLE `counter_sales` (
  `id` varchar(191) NOT NULL,
  `receiptNumber` varchar(191) NOT NULL,
  `customerName` varchar(191) DEFAULT 'Walk-in Customer',
  `customerPhone` varchar(191) DEFAULT NULL,
  `totalAmount` decimal(12,2) NOT NULL DEFAULT 0.00,
  `totalTax` decimal(12,2) NOT NULL DEFAULT 0.00,
  `totalProfit` decimal(12,2) NOT NULL DEFAULT 0.00,
  `paymentMode` varchar(191) NOT NULL DEFAULT 'CASH',
  `roundOff` decimal(12,2) NOT NULL DEFAULT 0.00,
  `financialYearId` varchar(191) NOT NULL,
  `createdAt` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `CounterSales_receiptNumber_key` (`receiptNumber`),
  KEY `CounterSales_financialYearId_fkey` (`financialYearId`),
  CONSTRAINT `CounterSales_financialYearId_fkey` FOREIGN KEY (`financialYearId`) REFERENCES `financialyear` (`id`) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Dedicated Counter Sale Items table
CREATE TABLE `counter_sale_items` (
  `id` varchar(191) NOT NULL,
  `counterSaleId` varchar(191) NOT NULL,
  `batchId` varchar(191) NOT NULL,
  `quantity` int(11) NOT NULL,
  `unitPrice` decimal(12,2) NOT NULL DEFAULT 0.00,
  `unitPurchasePrice` decimal(12,2) NOT NULL DEFAULT 0.00,
  PRIMARY KEY (`id`),
  KEY `CounterSaleItem_counterSaleId_fkey` (`counterSaleId`),
  KEY `CounterSaleItem_batchId_fkey` (`batchId`),
  CONSTRAINT `CounterSaleItem_counterSaleId_fkey` FOREIGN KEY (`counterSaleId`) REFERENCES `counter_sales` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `CounterSaleItem_batchId_fkey` FOREIGN KEY (`batchId`) REFERENCES `batch` (`id`) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Marketer Master Table
CREATE TABLE `marketer_master` (
  `id` varchar(191) NOT NULL,
  `name` varchar(191) NOT NULL,
  `code` varchar(191) DEFAULT NULL,
  `contactPerson` varchar(191) DEFAULT NULL,
  `phone` varchar(191) DEFAULT NULL,
  `email` varchar(191) DEFAULT NULL,
  `address` text DEFAULT NULL,
  `createdAt` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  `updatedAt` datetime(3) NOT NULL DEFAULT current_timestamp(3) ON UPDATE current_timestamp(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `MarketerMaster_name_key` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Manufacturer Master Table
CREATE TABLE `manufacturer_master` (
  `id` varchar(191) NOT NULL,
  `name` varchar(191) NOT NULL,
  `code` varchar(191) DEFAULT NULL,
  `contactPerson` varchar(191) DEFAULT NULL,
  `phone` varchar(191) DEFAULT NULL,
  `email` varchar(191) DEFAULT NULL,
  `address` text DEFAULT NULL,
  `createdAt` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  `updatedAt` datetime(3) NOT NULL DEFAULT current_timestamp(3) ON UPDATE current_timestamp(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `ManufacturerMaster_name_key` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Product Type Master Table
CREATE TABLE `product_type_master` (
  `id` varchar(191) NOT NULL,
  `name` varchar(191) NOT NULL,
  `code` varchar(191) DEFAULT NULL,
  `description` varchar(255) DEFAULT NULL,
  `createdAt` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  `updatedAt` datetime(3) NOT NULL DEFAULT current_timestamp(3) ON UPDATE current_timestamp(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `ProductTypeMaster_name_key` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Pre-populate initial master data
INSERT IGNORE INTO `manufacturer_master` (`id`, `name`, `code`, `createdAt`, `updatedAt`)
SELECT CONCAT('mfr_', MD5(manufacturer)), manufacturer, UPPER(SUBSTRING(manufacturer, 1, 6)), NOW(), NOW()
FROM (SELECT DISTINCT manufacturer FROM product WHERE manufacturer IS NOT NULL AND manufacturer <> '') AS t;

INSERT IGNORE INTO `product_type_master` (`id`, `name`, `code`, `description`, `createdAt`, `updatedAt`)
SELECT CONCAT('pt_', MD5(form)), form, UPPER(SUBSTRING(form, 1, 4)), CONCAT(form, ' Dosage Form'), NOW(), NOW()
FROM (SELECT DISTINCT form FROM product WHERE form IS NOT NULL AND form <> '') AS t;

INSERT IGNORE INTO `product_type_master` (`id`, `name`, `code`, `description`, `createdAt`, `updatedAt`) VALUES
('pt_tablet', 'TABLET', 'TAB', 'Oral solid dosage form', NOW(), NOW()),
('pt_capsule', 'CAPSULE', 'CAP', 'Encapsulated oral dosage form', NOW(), NOW()),
('pt_syrup', 'SYRUP', 'SYR', 'Liquid oral solution/syrup', NOW(), NOW()),
('pt_injection', 'INJECTION', 'INJ', 'Sterile parenteral injection', NOW(), NOW()),
('pt_ointment', 'OINTMENT', 'OINT', 'Topical semi-solid ointment', NOW(), NOW()),
('pt_drops', 'DROPS', 'DRP', 'Ophthalmic/Otic/Oral drops', NOW(), NOW()),
('pt_suspension', 'SUSPENSION', 'SUSP', 'Liquid oral suspension', NOW(), NOW()),
('pt_inhaler', 'INHALER', 'INH', 'Aerosol inhalation canister', NOW(), NOW())
ON DUPLICATE KEY UPDATE `updatedAt` = NOW();

INSERT IGNORE INTO `marketer_master` (`id`, `name`, `code`, `createdAt`, `updatedAt`) VALUES
('mkt_cipla', 'Cipla Health Ltd', 'CIPLA', NOW(), NOW()),
('mkt_sun', 'Sun Pharma Laboratories', 'SUN', NOW(), NOW()),
('mkt_mankind', 'Mankind Pharma Ltd', 'MANKIND', NOW(), NOW()),
('mkt_alembic', 'Alembic Pharmaceuticals Ltd', 'ALEMBIC', NOW(), NOW()),
('mkt_torrent', 'Torrent Pharmaceuticals', 'TORRENT', NOW(), NOW()),
('mkt_abbott', 'Abbott India Ltd', 'ABBOTT', NOW(), NOW())
ON DUPLICATE KEY UPDATE `updatedAt` = NOW();

-- 8. Add email & address to vendor and hospital to doctor
ALTER TABLE `vendor` ADD COLUMN `email` varchar(191) DEFAULT NULL;
ALTER TABLE `vendor` ADD COLUMN `address` text DEFAULT NULL;
ALTER TABLE `doctor` ADD COLUMN `hospital` varchar(191) DEFAULT NULL;
