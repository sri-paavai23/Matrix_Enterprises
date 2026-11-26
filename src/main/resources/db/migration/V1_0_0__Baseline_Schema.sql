-- ============================================================================
-- MATRIX AI PHARMACY ERP - V1.0.0 BASELINE SCHEMA MIGRATION
-- Preserves all existing 24 MariaDB tables, constraints, keys and indexes
-- ============================================================================

SET FOREIGN_KEY_CHECKS = 0;

-- Table: accountgroup
CREATE TABLE `accountgroup` (
  `id` varchar(191) NOT NULL,
  `name` varchar(191) NOT NULL,
  `nature` varchar(191) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: auditlog
CREATE TABLE `auditlog` (
  `id` varchar(191) NOT NULL,
  `actorId` varchar(191) DEFAULT NULL,
  `actorName` varchar(191) DEFAULT NULL,
  `actorRole` varchar(191) DEFAULT NULL,
  `action` varchar(191) NOT NULL,
  `entityType` varchar(191) NOT NULL,
  `entityId` varchar(191) DEFAULT NULL,
  `reason` text DEFAULT NULL,
  `details` text DEFAULT NULL,
  `ipAddress` varchar(191) DEFAULT NULL,
  `correlationId` varchar(191) DEFAULT NULL,
  `timestamp` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  PRIMARY KEY (`id`),
  KEY `AuditLog_action_idx` (`action`),
  KEY `AuditLog_entity_idx` (`entityType`,`entityId`),
  KEY `AuditLog_actor_idx` (`actorId`),
  KEY `AuditLog_timestamp_idx` (`timestamp`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: batch
CREATE TABLE `batch` (
  `id` varchar(191) NOT NULL,
  `productId` varchar(191) NOT NULL,
  `batchNumber` varchar(191) NOT NULL,
  `expiryDate` datetime(3) NOT NULL,
  `mrp` double NOT NULL,
  `purchasePrice` double NOT NULL,
  `sellingPrice` double NOT NULL DEFAULT 0,
  `currentStock` int(11) NOT NULL,
  `locationRack` varchar(191) DEFAULT NULL,
  `createdAt` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  `updatedAt` datetime(3) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_batch_prod_num` (`productId`,`batchNumber`),
  KEY `idx_batch_expiry` (`expiryDate`),
  CONSTRAINT `Batch_productId_fkey` FOREIGN KEY (`productId`) REFERENCES `product` (`id`) ON UPDATE CASCADE,
  CONSTRAINT `chk_batch_stock` CHECK (`currentStock` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: businesssettings
CREATE TABLE `businesssettings` (
  `id` varchar(191) NOT NULL DEFAULT '1',
  `pharmacyName` varchar(191) NOT NULL,
  `dlNumber` varchar(191) NOT NULL,
  `gstin` varchar(191) NOT NULL,
  `contactInfo` varchar(191) NOT NULL,
  `ownerDetails` varchar(191) NOT NULL,
  `updatedAt` datetime(3) NOT NULL,
  `dlNumber2` varchar(191) NOT NULL DEFAULT '',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: compliancereportexport
CREATE TABLE `compliancereportexport` (
  `id` varchar(191) NOT NULL,
  `financialYearId` varchar(191) NOT NULL,
  `gstReturnPeriodId` varchar(191) DEFAULT NULL,
  `reportType` varchar(191) NOT NULL,
  `format` varchar(191) NOT NULL,
  `dateFrom` datetime(3) NOT NULL,
  `dateTo` datetime(3) NOT NULL,
  `recordCount` int(11) NOT NULL DEFAULT 0,
  `fileReference` varchar(191) NOT NULL,
  `fileHash` varchar(191) DEFAULT NULL,
  `fileSizeBytes` int(11) NOT NULL DEFAULT 0,
  `generatedBy` varchar(191) DEFAULT NULL,
  `status` varchar(191) NOT NULL DEFAULT 'GENERATED',
  `createdAt` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  PRIMARY KEY (`id`),
  KEY `ComplianceReportExport_financialYearId_fkey` (`financialYearId`),
  KEY `ComplianceReportExport_gstReturnPeriodId_fkey` (`gstReturnPeriodId`),
  KEY `ComplianceReportExport_reportType_idx` (`reportType`),
  KEY `ComplianceReportExport_createdAt_idx` (`createdAt`),
  CONSTRAINT `ComplianceReportExport_financialYearId_fkey` FOREIGN KEY (`financialYearId`) REFERENCES `financialyear` (`id`) ON UPDATE CASCADE,
  CONSTRAINT `ComplianceReportExport_gstReturnPeriodId_fkey` FOREIGN KEY (`gstReturnPeriodId`) REFERENCES `gstreturnperiod` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: customer
CREATE TABLE `customer` (
  `id` varchar(191) NOT NULL,
  `name` varchar(191) NOT NULL,
  `phone` varchar(191) DEFAULT NULL,
  `address` varchar(191) DEFAULT NULL,
  `isSeniorCitizen` tinyint(1) NOT NULL DEFAULT 0,
  `ledgerId` varchar(191) DEFAULT NULL,
  `gstin` varchar(191) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `Customer_ledgerId_fkey` (`ledgerId`),
  KEY `idx_customer_phone` (`phone`),
  CONSTRAINT `Customer_ledgerId_fkey` FOREIGN KEY (`ledgerId`) REFERENCES `ledger` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: doctor
CREATE TABLE `doctor` (
  `id` varchar(191) NOT NULL,
  `name` varchar(191) NOT NULL,
  `registrationNumber` varchar(191) NOT NULL,
  `phone` varchar(191) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: financialyear
CREATE TABLE `financialyear` (
  `id` varchar(191) NOT NULL,
  `name` varchar(191) NOT NULL,
  `startDate` datetime(3) NOT NULL,
  `endDate` datetime(3) NOT NULL,
  `isActive` tinyint(1) NOT NULL DEFAULT 0,
  `isClosed` tinyint(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: gstreturnperiod
CREATE TABLE `gstreturnperiod` (
  `id` varchar(191) NOT NULL,
  `financialYearId` varchar(191) NOT NULL,
  `returnType` varchar(191) NOT NULL,
  `periodMonth` int(11) NOT NULL,
  `periodYear` int(11) NOT NULL,
  `status` varchar(191) NOT NULL DEFAULT 'DRAFT',
  `filingDate` datetime(3) DEFAULT NULL,
  `arnNumber` varchar(191) DEFAULT NULL,
  `totalTaxableAmount` decimal(14,2) NOT NULL DEFAULT 0.00,
  `totalCgst` decimal(14,2) NOT NULL DEFAULT 0.00,
  `totalSgst` decimal(14,2) NOT NULL DEFAULT 0.00,
  `totalIgst` decimal(14,2) NOT NULL DEFAULT 0.00,
  `totalCess` decimal(14,2) NOT NULL DEFAULT 0.00,
  `itcClaimed` decimal(14,2) NOT NULL DEFAULT 0.00,
  `notes` text DEFAULT NULL,
  `createdAt` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  `updatedAt` datetime(3) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `GstReturnPeriod_unique_period` (`financialYearId`,`returnType`,`periodYear`,`periodMonth`),
  KEY `GstReturnPeriod_financialYearId_fkey` (`financialYearId`),
  KEY `GstReturnPeriod_type_status_idx` (`returnType`,`status`),
  CONSTRAINT `GstReturnPeriod_financialYearId_fkey` FOREIGN KEY (`financialYearId`) REFERENCES `financialyear` (`id`) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: journalentry
CREATE TABLE `journalentry` (
  `id` varchar(191) NOT NULL,
  `voucherNumber` varchar(191) NOT NULL,
  `voucherType` varchar(191) NOT NULL,
  `date` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  `financialYearId` varchar(191) NOT NULL,
  `narration` varchar(191) DEFAULT NULL,
  `saleId` varchar(191) DEFAULT NULL,
  `purchaseId` varchar(191) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `JournalEntry_voucherNumber_key` (`voucherNumber`),
  UNIQUE KEY `JournalEntry_saleId_key` (`saleId`),
  UNIQUE KEY `JournalEntry_purchaseId_key` (`purchaseId`),
  KEY `JournalEntry_financialYearId_fkey` (`financialYearId`),
  CONSTRAINT `JournalEntry_financialYearId_fkey` FOREIGN KEY (`financialYearId`) REFERENCES `financialyear` (`id`) ON UPDATE CASCADE,
  CONSTRAINT `JournalEntry_purchaseId_fkey` FOREIGN KEY (`purchaseId`) REFERENCES `purchase` (`id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `JournalEntry_saleId_fkey` FOREIGN KEY (`saleId`) REFERENCES `sale` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: journalline
CREATE TABLE `journalline` (
  `id` varchar(191) NOT NULL,
  `journalEntryId` varchar(191) NOT NULL,
  `ledgerId` varchar(191) NOT NULL,
  `debit` double NOT NULL DEFAULT 0,
  `credit` double NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `JournalLine_journalEntryId_fkey` (`journalEntryId`),
  KEY `JournalLine_ledgerId_fkey` (`ledgerId`),
  CONSTRAINT `JournalLine_journalEntryId_fkey` FOREIGN KEY (`journalEntryId`) REFERENCES `journalentry` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `JournalLine_ledgerId_fkey` FOREIGN KEY (`ledgerId`) REFERENCES `ledger` (`id`) ON UPDATE CASCADE,
  CONSTRAINT `chk_journalline_debit` CHECK (`debit` >= 0),
  CONSTRAINT `chk_journalline_credit` CHECK (`credit` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: ledger
CREATE TABLE `ledger` (
  `id` varchar(191) NOT NULL,
  `groupId` varchar(191) NOT NULL,
  `name` varchar(191) NOT NULL,
  `financialYearId` varchar(191) NOT NULL,
  `openingBalance` double NOT NULL DEFAULT 0,
  `balanceType` varchar(191) NOT NULL,
  `currentBalance` double NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `Ledger_groupId_fkey` (`groupId`),
  KEY `Ledger_financialYearId_fkey` (`financialYearId`),
  CONSTRAINT `Ledger_financialYearId_fkey` FOREIGN KEY (`financialYearId`) REFERENCES `financialyear` (`id`) ON UPDATE CASCADE,
  CONSTRAINT `Ledger_groupId_fkey` FOREIGN KEY (`groupId`) REFERENCES `accountgroup` (`id`) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: product
CREATE TABLE `product` (
  `id` varchar(191) NOT NULL,
  `name` varchar(191) NOT NULL,
  `manufacturer` varchar(191) NOT NULL,
  `category` varchar(191) NOT NULL,
  `hsnCode` varchar(191) NOT NULL,
  `taxRate` double NOT NULL DEFAULT 12,
  `isPrescriptionRequired` tinyint(1) NOT NULL DEFAULT 0,
  `scheduleH1` tinyint(1) NOT NULL DEFAULT 0,
  `packSize` int(11) NOT NULL DEFAULT 1,
  `embedding` vector(384) DEFAULT NULL,
  `form` varchar(191) NOT NULL DEFAULT 'TABLET',
  `expiry_date` date DEFAULT NULL,
  PRIMARY KEY (`id`),
  FULLTEXT KEY `Product_name_idx` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: purchase
CREATE TABLE `purchase` (
  `id` varchar(191) NOT NULL,
  `vendorId` varchar(191) NOT NULL,
  `invoiceNumber` varchar(191) NOT NULL,
  `totalAmount` double NOT NULL,
  `status` varchar(191) NOT NULL,
  `financialYearId` varchar(191) NOT NULL,
  `date` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `Purchase_invoiceNumber_key` (`invoiceNumber`),
  KEY `Purchase_financialYearId_fkey` (`financialYearId`),
  KEY `idx_purchase_vendor_inv_fy` (`vendorId`,`invoiceNumber`,`financialYearId`),
  CONSTRAINT `Purchase_financialYearId_fkey` FOREIGN KEY (`financialYearId`) REFERENCES `financialyear` (`id`) ON UPDATE CASCADE,
  CONSTRAINT `Purchase_vendorId_fkey` FOREIGN KEY (`vendorId`) REFERENCES `vendor` (`id`) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: purchaseitem
CREATE TABLE `purchaseitem` (
  `id` varchar(191) NOT NULL,
  `purchaseId` varchar(191) NOT NULL,
  `batchId` varchar(191) NOT NULL,
  `quantity` int(11) NOT NULL,
  `purchasePrice` double NOT NULL,
  PRIMARY KEY (`id`),
  KEY `PurchaseItem_purchaseId_fkey` (`purchaseId`),
  KEY `PurchaseItem_batchId_fkey` (`batchId`),
  CONSTRAINT `PurchaseItem_batchId_fkey` FOREIGN KEY (`batchId`) REFERENCES `batch` (`id`) ON UPDATE CASCADE,
  CONSTRAINT `PurchaseItem_purchaseId_fkey` FOREIGN KEY (`purchaseId`) REFERENCES `purchase` (`id`) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: reconciliationitem
CREATE TABLE `reconciliationitem` (
  `id` varchar(191) NOT NULL,
  `reconciliationRunId` varchar(191) NOT NULL,
  `invoiceNumber` varchar(191) NOT NULL,
  `invoiceDate` datetime(3) DEFAULT NULL,
  `counterpartyGstin` varchar(191) DEFAULT NULL,
  `counterpartyName` varchar(191) DEFAULT NULL,
  `matchStatus` varchar(191) NOT NULL,
  `bookTaxableAmount` decimal(14,2) NOT NULL DEFAULT 0.00,
  `portalTaxableAmount` decimal(14,2) NOT NULL DEFAULT 0.00,
  `bookTaxAmount` decimal(14,2) NOT NULL DEFAULT 0.00,
  `portalTaxAmount` decimal(14,2) NOT NULL DEFAULT 0.00,
  `discrepancyReason` varchar(191) DEFAULT NULL,
  `resolutionStatus` varchar(191) NOT NULL DEFAULT 'PENDING',
  `resolvedAt` datetime(3) DEFAULT NULL,
  `resolvedBy` varchar(191) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `ReconciliationItem_runId_fkey` (`reconciliationRunId`),
  KEY `ReconciliationItem_invoiceNumber_idx` (`invoiceNumber`),
  KEY `ReconciliationItem_matchStatus_idx` (`matchStatus`),
  CONSTRAINT `ReconciliationItem_runId_fkey` FOREIGN KEY (`reconciliationRunId`) REFERENCES `reconciliationrun` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: reconciliationrun
CREATE TABLE `reconciliationrun` (
  `id` varchar(191) NOT NULL,
  `financialYearId` varchar(191) NOT NULL,
  `gstReturnPeriodId` varchar(191) DEFAULT NULL,
  `runType` varchar(191) NOT NULL,
  `status` varchar(191) NOT NULL DEFAULT 'COMPLETED',
  `sourceFileName` varchar(191) DEFAULT NULL,
  `sourceFileHash` varchar(191) DEFAULT NULL,
  `totalRecords` int(11) NOT NULL DEFAULT 0,
  `matchedRecords` int(11) NOT NULL DEFAULT 0,
  `mismatchedRecords` int(11) NOT NULL DEFAULT 0,
  `missingInBooks` int(11) NOT NULL DEFAULT 0,
  `missingInPortal` int(11) NOT NULL DEFAULT 0,
  `totalBookTaxable` decimal(14,2) NOT NULL DEFAULT 0.00,
  `totalPortalTaxable` decimal(14,2) NOT NULL DEFAULT 0.00,
  `totalTaxDifference` decimal(14,2) NOT NULL DEFAULT 0.00,
  `executedBy` varchar(191) DEFAULT NULL,
  `createdAt` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `ReconciliationRun_unique_hash` (`financialYearId`,`runType`,`sourceFileHash`),
  KEY `ReconciliationRun_financialYearId_fkey` (`financialYearId`),
  KEY `ReconciliationRun_gstReturnPeriodId_fkey` (`gstReturnPeriodId`),
  CONSTRAINT `ReconciliationRun_financialYearId_fkey` FOREIGN KEY (`financialYearId`) REFERENCES `financialyear` (`id`) ON UPDATE CASCADE,
  CONSTRAINT `ReconciliationRun_gstReturnPeriodId_fkey` FOREIGN KEY (`gstReturnPeriodId`) REFERENCES `gstreturnperiod` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: sale
CREATE TABLE `sale` (
  `id` varchar(191) NOT NULL,
  `invoiceNumber` varchar(191) NOT NULL,
  `customerId` varchar(191) DEFAULT NULL,
  `doctorId` varchar(191) DEFAULT NULL,
  `totalAmount` double NOT NULL,
  `totalProfit` double NOT NULL,
  `totalTax` double NOT NULL,
  `paymentMode` varchar(191) NOT NULL DEFAULT 'CASH',
  `financialYearId` varchar(191) NOT NULL,
  `createdAt` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  `roundOff` double NOT NULL DEFAULT 0,
  `source` varchar(191) NOT NULL DEFAULT 'POS',
  PRIMARY KEY (`id`),
  UNIQUE KEY `Sale_invoiceNumber_key` (`invoiceNumber`),
  KEY `Sale_customerId_fkey` (`customerId`),
  KEY `Sale_doctorId_fkey` (`doctorId`),
  KEY `Sale_financialYearId_fkey` (`financialYearId`),
  CONSTRAINT `Sale_customerId_fkey` FOREIGN KEY (`customerId`) REFERENCES `customer` (`id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `Sale_doctorId_fkey` FOREIGN KEY (`doctorId`) REFERENCES `doctor` (`id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `Sale_financialYearId_fkey` FOREIGN KEY (`financialYearId`) REFERENCES `financialyear` (`id`) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: saleitem
CREATE TABLE `saleitem` (
  `id` varchar(191) NOT NULL,
  `saleId` varchar(191) NOT NULL,
  `batchId` varchar(191) NOT NULL,
  `quantity` int(11) NOT NULL,
  `unitPrice` double NOT NULL,
  `unitPurchasePrice` double NOT NULL,
  PRIMARY KEY (`id`),
  KEY `SaleItem_saleId_fkey` (`saleId`),
  KEY `SaleItem_batchId_fkey` (`batchId`),
  CONSTRAINT `SaleItem_batchId_fkey` FOREIGN KEY (`batchId`) REFERENCES `batch` (`id`) ON UPDATE CASCADE,
  CONSTRAINT `SaleItem_saleId_fkey` FOREIGN KEY (`saleId`) REFERENCES `sale` (`id`) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: salesreturn
CREATE TABLE `salesreturn` (
  `id` varchar(191) NOT NULL,
  `originalSaleId` varchar(191) NOT NULL,
  `refundAmount` double NOT NULL,
  `reason` varchar(191) NOT NULL,
  `date` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  PRIMARY KEY (`id`),
  KEY `SalesReturn_originalSaleId_fkey` (`originalSaleId`),
  CONSTRAINT `SalesReturn_originalSaleId_fkey` FOREIGN KEY (`originalSaleId`) REFERENCES `sale` (`id`) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: stockadjustment
CREATE TABLE `stockadjustment` (
  `id` varchar(191) NOT NULL,
  `batchId` varchar(191) NOT NULL,
  `type` varchar(191) NOT NULL,
  `reason` varchar(191) NOT NULL,
  `quantity` int(11) NOT NULL,
  `createdAt` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  PRIMARY KEY (`id`),
  KEY `StockAdjustment_batchId_fkey` (`batchId`),
  CONSTRAINT `StockAdjustment_batchId_fkey` FOREIGN KEY (`batchId`) REFERENCES `batch` (`id`) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: subscription
CREATE TABLE `subscription` (
  `id` varchar(191) NOT NULL,
  `customerId` varchar(191) NOT NULL,
  `medicines` varchar(191) NOT NULL,
  `frequencyDays` int(11) NOT NULL DEFAULT 30,
  `nextDeliveryDate` datetime(3) NOT NULL,
  `deliveryStatus` varchar(191) NOT NULL DEFAULT 'Pending',
  `isActive` tinyint(1) NOT NULL DEFAULT 1,
  `createdAt` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  PRIMARY KEY (`id`),
  KEY `Subscription_customerId_fkey` (`customerId`),
  CONSTRAINT `Subscription_customerId_fkey` FOREIGN KEY (`customerId`) REFERENCES `customer` (`id`) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: user
CREATE TABLE `user` (
  `id` varchar(191) NOT NULL,
  `name` varchar(191) NOT NULL,
  `pinCode` varchar(191) NOT NULL,
  `role` varchar(191) NOT NULL,
  `isActive` tinyint(1) NOT NULL DEFAULT 1,
  `createdAt` datetime(3) NOT NULL DEFAULT current_timestamp(3),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Table: vendor
CREATE TABLE `vendor` (
  `id` varchar(191) NOT NULL,
  `companyName` varchar(191) NOT NULL,
  `contactPerson` varchar(191) NOT NULL,
  `phone` varchar(191) NOT NULL,
  `gstin` varchar(191) NOT NULL,
  `ledgerId` varchar(191) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `Vendor_ledgerId_fkey` (`ledgerId`),
  CONSTRAINT `Vendor_ledgerId_fkey` FOREIGN KEY (`ledgerId`) REFERENCES `ledger` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;
