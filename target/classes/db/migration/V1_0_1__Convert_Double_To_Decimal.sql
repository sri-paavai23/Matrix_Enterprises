-- ==============================================================================
-- MATRIX AI PHARMACY ERP - V1.0.1 SCHEMA MIGRATION
-- Precision Monetary Fields: Convert DOUBLE to DECIMAL(12,2)
-- Complies with strict financial rules: Never use float/double for financial values
-- ==============================================================================

-- 1. Batch pricing
ALTER TABLE `batch` 
    MODIFY `mrp` DECIMAL(12,2) NOT NULL,
    MODIFY `purchasePrice` DECIMAL(12,2) NOT NULL,
    MODIFY `sellingPrice` DECIMAL(12,2) NOT NULL DEFAULT 0.00;

-- 2. Journal line financial values
ALTER TABLE `journalline` 
    MODIFY `debit` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    MODIFY `credit` DECIMAL(12,2) NOT NULL DEFAULT 0.00;

-- 3. General ledger balances
ALTER TABLE `ledger` 
    MODIFY `openingBalance` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    MODIFY `currentBalance` DECIMAL(12,2) NOT NULL DEFAULT 0.00;

-- 4. Purchases and items
ALTER TABLE `purchase` 
    MODIFY `totalAmount` DECIMAL(12,2) NOT NULL DEFAULT 0.00;

ALTER TABLE `purchaseitem` 
    MODIFY `purchasePrice` DECIMAL(12,2) NOT NULL DEFAULT 0.00;

-- 5. Sales and items
ALTER TABLE `sale` 
    MODIFY `totalAmount` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    MODIFY `totalProfit` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    MODIFY `totalTax` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    MODIFY `roundOff` DECIMAL(12,2) NOT NULL DEFAULT 0.00;

ALTER TABLE `saleitem` 
    MODIFY `unitPrice` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    MODIFY `unitPurchasePrice` DECIMAL(12,2) NOT NULL DEFAULT 0.00;

-- 6. Sales returns
ALTER TABLE `salesreturn` 
    MODIFY `refundAmount` DECIMAL(12,2) NOT NULL DEFAULT 0.00;

