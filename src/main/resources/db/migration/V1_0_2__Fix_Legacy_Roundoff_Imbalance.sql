-- ==============================================================================
-- MATRIX AI PHARMACY ERP - V1.0.2 SCHEMA & DATA MIGRATION
-- Correct legacy JavaScript float rounding difference (1 paisa / 0.01) on historical journal entry
-- Ensures double-entry trial balance debits and credits balance to exact 0.00 difference
-- ==============================================================================

UPDATE `journalline` 
SET `credit` = 0.34 
WHERE `id` = 'd3497ac0-0963-49f1-a76b-80cddfdc5be7' AND `credit` = 0.33;

UPDATE `ledger` 
SET `currentBalance` = -0.34 
WHERE `id` = 'e5e8a294-f74f-4c89-92a6-df46f7feadb8' AND `currentBalance` = -0.33;

