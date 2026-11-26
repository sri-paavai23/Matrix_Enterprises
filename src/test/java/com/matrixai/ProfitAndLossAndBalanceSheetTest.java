package com.matrixai;

import com.matrixai.entity.*;
import com.matrixai.repository.*;
import com.matrixai.service.AccountingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@DisplayName("Profit & Loss Statement, Balance Sheet & Manual Voucher Tests")
public class ProfitAndLossAndBalanceSheetTest {

    @Test
    @DisplayName("Verify Profit & Loss Statement calculates Gross Profit, COGS and Net Profit accurately")
    void testProfitAndLossCalculation() {
        LedgerRepository ledgerRepo = Mockito.mock(LedgerRepository.class);
        JournalEntryRepository entryRepo = Mockito.mock(JournalEntryRepository.class);
        JournalLineRepository lineRepo = Mockito.mock(JournalLineRepository.class);
        FinancialYearRepository fyRepo = Mockito.mock(FinancialYearRepository.class);
        AuditLogRepository auditRepo = Mockito.mock(AuditLogRepository.class);
        BatchRepository batchRepo = Mockito.mock(BatchRepository.class);

        AccountingService service = new AccountingService(ledgerRepo, entryRepo, lineRepo, fyRepo, auditRepo, batchRepo);

        AccountGroup incomeGroup = new AccountGroup();
        incomeGroup.setName("Direct Incomes");
        incomeGroup.setNature("Income");

        AccountGroup purchaseGroup = new AccountGroup();
        purchaseGroup.setName("Purchase Accounts");
        purchaseGroup.setNature("Expense");

        AccountGroup expenseGroup = new AccountGroup();
        expenseGroup.setName("Indirect Expenses");
        expenseGroup.setNature("Expense");

        Ledger salesLedger = new Ledger();
        salesLedger.setId("led_sales");
        salesLedger.setName("Pharmacy Sales Account");
        salesLedger.setAccountGroup(incomeGroup);

        Ledger returnLedger = new Ledger();
        returnLedger.setId("led_ret");
        returnLedger.setName("Sales Return Account");
        returnLedger.setAccountGroup(incomeGroup);

        Ledger purLedger = new Ledger();
        purLedger.setId("led_pur");
        purLedger.setName("Purchase Account");
        purLedger.setAccountGroup(purchaseGroup);

        Ledger rentLedger = new Ledger();
        rentLedger.setId("led_rent");
        rentLedger.setName("Shop Rent Expense");
        rentLedger.setAccountGroup(expenseGroup);

        when(ledgerRepo.findAll()).thenReturn(List.of(salesLedger, returnLedger, purLedger, rentLedger));

        JournalEntry entry = new JournalEntry();
        entry.setDate(LocalDateTime.of(2026, 5, 10, 10, 0));

        // Credit Sales ₹50,000
        JournalLine sLine = new JournalLine();
        sLine.setJournalEntry(entry);
        sLine.setLedger(salesLedger);
        sLine.setDebit(BigDecimal.ZERO);
        sLine.setCredit(BigDecimal.valueOf(50000.0));

        // Debit Sales Return ₹2,000
        JournalLine rLine = new JournalLine();
        rLine.setJournalEntry(entry);
        rLine.setLedger(returnLedger);
        rLine.setDebit(BigDecimal.valueOf(2000.0));
        rLine.setCredit(BigDecimal.ZERO);

        // Debit Purchase ₹30,000
        JournalLine pLine = new JournalLine();
        pLine.setJournalEntry(entry);
        pLine.setLedger(purLedger);
        pLine.setDebit(BigDecimal.valueOf(30000.0));
        pLine.setCredit(BigDecimal.ZERO);

        // Debit Rent Expense ₹5,000
        JournalLine expLine = new JournalLine();
        expLine.setJournalEntry(entry);
        expLine.setLedger(rentLedger);
        expLine.setDebit(BigDecimal.valueOf(5000.0));
        expLine.setCredit(BigDecimal.ZERO);

        when(lineRepo.findAll()).thenReturn(List.of(sLine, rLine, pLine, expLine));

        // Stock in batches: 100 units at purchase price ₹100 = ₹10,000
        Batch batch = new Batch();
        batch.setCurrentStock(100);
        batch.setPurchasePrice(BigDecimal.valueOf(100.0));
        when(batchRepo.findAll()).thenReturn(List.of(batch));

        LocalDate from = LocalDate.of(2026, 5, 1);
        LocalDate to = LocalDate.of(2026, 5, 31);

        AccountingService.ProfitAndLossStatement pnl = service.generateProfitAndLossStatement(from, to);

        assertEquals(0, BigDecimal.valueOf(50000.0).compareTo(pnl.grossSales), "Gross Sales must be 50,000");
        assertEquals(0, BigDecimal.valueOf(2000.0).compareTo(pnl.salesReturns), "Returns must be 2,000");
        assertEquals(0, BigDecimal.valueOf(48000.0).compareTo(pnl.netSalesRevenue), "Net Revenue must be 48,000");
        assertEquals(0, BigDecimal.valueOf(10000.0).compareTo(pnl.closingStock), "Closing Stock must be 10,000");
        assertEquals(0, BigDecimal.valueOf(20000.0).compareTo(pnl.cogs), "COGS must be 20,000 (Purchases 30k - Stock 10k)");
        assertEquals(0, BigDecimal.valueOf(28000.0).compareTo(pnl.grossProfit), "Gross Profit must be 28,000");
        assertEquals(0, BigDecimal.valueOf(5000.0).compareTo(pnl.totalOperatingExpenses), "Expenses must be 5,000");
        assertEquals(0, BigDecimal.valueOf(23000.0).compareTo(pnl.netProfit), "Net Profit must be 23,000");
        assertTrue(pnl.isNetProfit);
    }

    @Test
    @DisplayName("Verify Balance Sheet fundamental accounting invariant (Assets = Liabilities + Equity)")
    void testBalanceSheetEquality() {
        LedgerRepository ledgerRepo = Mockito.mock(LedgerRepository.class);
        JournalLineRepository lineRepo = Mockito.mock(JournalLineRepository.class);
        BatchRepository batchRepo = Mockito.mock(BatchRepository.class);

        AccountingService service = new AccountingService(ledgerRepo, null, lineRepo, null, null, batchRepo);

        AccountGroup assetGroup = new AccountGroup();
        assetGroup.setName("Current Assets");
        assetGroup.setNature("Asset");

        AccountGroup liabGroup = new AccountGroup();
        liabGroup.setName("Current Liabilities");
        liabGroup.setNature("Liability");

        AccountGroup capitalGroup = new AccountGroup();
        capitalGroup.setName("Capital Account");
        capitalGroup.setNature("Liability");

        AccountGroup incomeGroup = new AccountGroup();
        incomeGroup.setName("Direct Incomes");
        incomeGroup.setNature("Income");

        Ledger cashLedger = new Ledger();
        cashLedger.setId("led_cash");
        cashLedger.setName("Cash in Hand");
        cashLedger.setAccountGroup(assetGroup);

        Ledger bankLedger = new Ledger();
        bankLedger.setId("led_bank");
        bankLedger.setName("Bank Current Account");
        bankLedger.setAccountGroup(assetGroup);

        Ledger debtorLedger = new Ledger();
        debtorLedger.setId("led_deb");
        debtorLedger.setName("Sundry Debtors");
        debtorLedger.setAccountGroup(assetGroup);

        Ledger inputGstLedger = new Ledger();
        inputGstLedger.setId("led_igst");
        inputGstLedger.setName("Input CGST Account");
        inputGstLedger.setAccountGroup(assetGroup);

        Ledger credLedger = new Ledger();
        credLedger.setId("led_cred");
        credLedger.setName("Sundry Creditors");
        credLedger.setAccountGroup(liabGroup);

        Ledger outputGstLedger = new Ledger();
        outputGstLedger.setId("led_ogst");
        outputGstLedger.setName("Output CGST Account");
        outputGstLedger.setAccountGroup(liabGroup);

        Ledger capLedger = new Ledger();
        capLedger.setId("led_cap");
        capLedger.setName("Capital Account");
        capLedger.setAccountGroup(capitalGroup);

        Ledger salesLedger = new Ledger();
        salesLedger.setId("led_sal");
        salesLedger.setName("Pharmacy Sales Account");
        salesLedger.setAccountGroup(incomeGroup);

        when(ledgerRepo.findAll()).thenReturn(List.of(cashLedger, bankLedger, debtorLedger, inputGstLedger,
                credLedger, outputGstLedger, capLedger, salesLedger));

        JournalEntry entry = new JournalEntry();
        entry.setDate(LocalDateTime.of(2026, 6, 15, 12, 0));

        // Assets lines
        JournalLine lCash = new JournalLine(); lCash.setJournalEntry(entry); lCash.setLedger(cashLedger); lCash.setDebit(BigDecimal.valueOf(15000)); lCash.setCredit(BigDecimal.ZERO);
        JournalLine lBank = new JournalLine(); lBank.setJournalEntry(entry); lBank.setLedger(bankLedger); lBank.setDebit(BigDecimal.valueOf(25000)); lBank.setCredit(BigDecimal.ZERO);
        JournalLine lDeb = new JournalLine(); lDeb.setJournalEntry(entry); lDeb.setLedger(debtorLedger); lDeb.setDebit(BigDecimal.valueOf(8000)); lDeb.setCredit(BigDecimal.ZERO);
        JournalLine lInGst = new JournalLine(); lInGst.setJournalEntry(entry); lInGst.setLedger(inputGstLedger); lInGst.setDebit(BigDecimal.valueOf(2000)); lInGst.setCredit(BigDecimal.ZERO);

        // Liabilities & Equity lines
        JournalLine lCred = new JournalLine(); lCred.setJournalEntry(entry); lCred.setLedger(credLedger); lCred.setDebit(BigDecimal.ZERO); lCred.setCredit(BigDecimal.valueOf(12000));
        JournalLine lOutGst = new JournalLine(); lOutGst.setJournalEntry(entry); lOutGst.setLedger(outputGstLedger); lOutGst.setDebit(BigDecimal.ZERO); lOutGst.setCredit(BigDecimal.valueOf(5000));
        JournalLine lCap = new JournalLine(); lCap.setJournalEntry(entry); lCap.setLedger(capLedger); lCap.setDebit(BigDecimal.ZERO); lCap.setCredit(BigDecimal.valueOf(20000));
        JournalLine lSal = new JournalLine(); lSal.setJournalEntry(entry); lSal.setLedger(salesLedger); lSal.setDebit(BigDecimal.ZERO); lSal.setCredit(BigDecimal.valueOf(23000)); // Retained earnings

        when(lineRepo.findAll()).thenReturn(List.of(lCash, lBank, lDeb, lInGst, lCred, lOutGst, lCap, lSal));

        // Closing stock ₹10,000
        Batch batch = new Batch();
        batch.setCurrentStock(50);
        batch.setPurchasePrice(BigDecimal.valueOf(200.0));
        when(batchRepo.findAll()).thenReturn(List.of(batch));

        LocalDate asOf = LocalDate.of(2026, 6, 30);
        AccountingService.BalanceSheet bs = service.generateBalanceSheet(asOf);

        assertEquals(0, BigDecimal.valueOf(15000).compareTo(bs.cashInHand));
        assertEquals(0, BigDecimal.valueOf(25000).compareTo(bs.bankBalances));
        assertEquals(0, BigDecimal.valueOf(8000).compareTo(bs.sundryDebtors));
        assertEquals(0, BigDecimal.valueOf(10000).compareTo(bs.closingStockValuation));
        assertEquals(0, BigDecimal.valueOf(2000).compareTo(bs.inputGstCredit));
        assertEquals(0, BigDecimal.valueOf(60000).compareTo(bs.totalAssets), "Total Assets must be 60,000");

        assertEquals(0, BigDecimal.valueOf(12000).compareTo(bs.sundryCreditors));
        assertEquals(0, BigDecimal.valueOf(5000).compareTo(bs.outputGstLiability));
        assertEquals(0, BigDecimal.valueOf(20000).compareTo(bs.capitalAccount));
        assertEquals(0, BigDecimal.valueOf(23000).compareTo(bs.retainedEarnings));
        assertEquals(0, BigDecimal.valueOf(60000).compareTo(bs.totalLiabilitiesAndEquity), "Total Liabilities & Equity must be 60,000");

        assertTrue(bs.isBalanced, "Balance Sheet must be perfectly balanced");
    }

    @Test
    @DisplayName("Block unbalanced manual journal vouchers and vouchers on closed FY")
    void testManualJournalVoucherValidation() {
        LedgerRepository ledgerRepo = Mockito.mock(LedgerRepository.class);
        JournalEntryRepository entryRepo = Mockito.mock(JournalEntryRepository.class);
        JournalLineRepository lineRepo = Mockito.mock(JournalLineRepository.class);
        FinancialYearRepository fyRepo = Mockito.mock(FinancialYearRepository.class);

        AccountingService service = new AccountingService(ledgerRepo, entryRepo, lineRepo, fyRepo, null);

        FinancialYear openFy = new FinancialYear();
        openFy.setId("fy_2026");
        openFy.setName("FY 2026-27");
        openFy.setClosed(false);
        when(fyRepo.findById("fy_2026")).thenReturn(Optional.of(openFy));

        FinancialYear closedFy = new FinancialYear();
        closedFy.setId("fy_closed");
        closedFy.setName("FY 2024-25");
        closedFy.setClosed(true);
        when(fyRepo.findById("fy_closed")).thenReturn(Optional.of(closedFy));

        // 1. Unbalanced voucher (Dr 1000 vs Cr 950)
        List<AccountingService.JournalLineRequest> unbalanced = List.of(
            new AccountingService.JournalLineRequest("led_1", BigDecimal.valueOf(1000), BigDecimal.ZERO),
            new AccountingService.JournalLineRequest("led_2", BigDecimal.ZERO, BigDecimal.valueOf(950))
        );

        assertThrows(IllegalStateException.class, () -> {
            service.createManualJournalVoucher("Journal", "Test voucher", LocalDate.now(), "fy_2026", unbalanced,
                    "usr_1", "Accountant", "ACCOUNTANT");
        }, "Must reject unbalanced journal voucher");

        // 2. Closed FY rejection
        List<AccountingService.JournalLineRequest> balanced = List.of(
            new AccountingService.JournalLineRequest("led_1", BigDecimal.valueOf(500), BigDecimal.ZERO),
            new AccountingService.JournalLineRequest("led_2", BigDecimal.ZERO, BigDecimal.valueOf(500))
        );

        assertThrows(IllegalStateException.class, () -> {
            service.createManualJournalVoucher("Journal", "Test voucher", LocalDate.now(), "fy_closed", balanced,
                    "usr_1", "Accountant", "ACCOUNTANT");
        }, "Must reject journal voucher against closed FY");
    }
}

