-- ==============================================================================
-- MATRIX PHARMACY ERP - V1.0.4 MIGRATION
-- Add contact info (email, address) to vendor and hospital to doctor
-- ==============================================================================

ALTER TABLE `vendor` ADD COLUMN `email` varchar(191) DEFAULT NULL;
ALTER TABLE `vendor` ADD COLUMN `address` text DEFAULT NULL;
ALTER TABLE `doctor` ADD COLUMN `hospital` varchar(191) DEFAULT NULL;
