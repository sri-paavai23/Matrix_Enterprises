package com.matrixai;

import com.matrixai.entity.*;
import com.matrixai.repository.*;
import com.matrixai.service.AccountingService;
import com.matrixai.service.SalesReturnService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@DisplayName("Sales Return & Accounting Trial Balance Tests")
public class SalesReturnAndAccountingTest {

    @Test
    @DisplayName("Prevent sales return refund exceeding original invoice total")
    void testRefundCeilingEnforcement() {
        SaleRepository saleRepo = Mockito.mock(SaleRepository.class);
        SalesReturnRepository returnRepo = Mockito.mock(SalesReturnRepository.class);

        SalesReturnService service = new SalesReturnService();
        ReflectionTestUtils.setField(service, "saleRepository", saleRepo);
        ReflectionTestUtils.setField(service, "salesReturnRepository", returnRepo);

        FinancialYear fy = new FinancialYear();
        fy.setId("fy_1");
        fy.setName("FY 2026-27");
        fy.setClosed(false);

        Sale sale = new Sale();
        sale.setId("sale_101");
        sale.setTotalAmount(java.math.BigDecimal.valueOf(100.0));
        sale.setFinancialYear(fy);
        when(saleRepo.findById("sale_101")).thenReturn(Optional.of(sale));

        // Existing return of 60.0
        SalesReturn r1 = new SalesReturn();
        r1.setRefundAmount(java.math.BigDecimal.valueOf(60.0));
        when(returnRepo.findByOriginalSaleId("sale_101")).thenReturn(List.of(r1));

        // Attempt to refund 50.0 (60 + 50 = 110 > 100)
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> {
            service.processReturn("sale_101", 50.0, "Customer Return", "usr_1", "Admin", "ADMIN");
        });

        assertTrue(ex.getMessage().contains("EXCEEDED") || ex.getMessage().contains("exceed"),
                "Must enforce refund ceiling: " + ex.getMessage());
    }

    @Test
    @DisplayName("Block sales return on closed financial year")
    void testClosedFinancialYearReturnBlock() {
        SaleRepository saleRepo = Mockito.mock(SaleRepository.class);

        SalesReturnService service = new SalesReturnService();
        ReflectionTestUtils.setField(service, "saleRepository", saleRepo);

        FinancialYear closedFy = new FinancialYear();
        closedFy.setId("fy_old");
        closedFy.setName("FY 2024-25");
        closedFy.setClosed(true); // CLOSED

        Sale sale = new Sale();
        sale.setId("sale_old");
        sale.setTotalAmount(java.math.BigDecimal.valueOf(500.0));
        sale.setFinancialYear(closedFy);
        when(saleRepo.findById("sale_old")).thenReturn(Optional.of(sale));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> {
            service.processReturn("sale_old", 100.0, "Customer Return", "usr_1", "Admin", "ADMIN");
        });

        assertTrue(ex.getMessage().contains("PROHIBITED") || ex.getMessage().contains("closed"),
                "Must reject returns against closed financial years: " + ex.getMessage());
    }

    @Test
    @DisplayName("Verify Trial Balance calculation and perfect balance equality (Σ Dr = Σ Cr)")
    void testTrialBalanceEquality() {
        LedgerRepository ledgerRepo = Mockito.mock(LedgerRepository.class);
        JournalLineRepository lineRepo = Mockito.mock(JournalLineRepository.class);

        AccountingService service = new AccountingService(ledgerRepo, null, lineRepo, null, null);

        Ledger cashLedger = new Ledger();
        cashLedger.setId("led_cash");
        cashLedger.setName("Cash in Hand");

        Ledger salesLedger = new Ledger();
        salesLedger.setId("led_sales");
        salesLedger.setName("Pharmacy Sales Account");

        when(ledgerRepo.findAll()).thenReturn(List.of(cashLedger, salesLedger));

        JournalEntry entry = new JournalEntry();
        entry.setDate(LocalDateTime.now());

        // Debit Cash ₹ 1000
        JournalLine line1 = new JournalLine();
        line1.setJournalEntry(entry);
        line1.setLedger(cashLedger);
        line1.setDebit(java.math.BigDecimal.valueOf(1000.0));
        line1.setCredit(java.math.BigDecimal.ZERO);

        // Credit Sales ₹ 1000
        JournalLine line2 = new JournalLine();
        line2.setJournalEntry(entry);
        line2.setLedger(salesLedger);
        line2.setDebit(java.math.BigDecimal.ZERO);
        line2.setCredit(java.math.BigDecimal.valueOf(1000.0));

        when(lineRepo.findAll()).thenReturn(List.of(line1, line2));

        AccountingService.TrialBalance tb = service.generateTrialBalance(LocalDate.now());

        assertTrue(tb.isBalanced, "Trial balance must be balanced");
        assertEquals(0, new java.math.BigDecimal("1000.00").compareTo(tb.totalDebit));
        assertEquals(0, new java.math.BigDecimal("1000.00").compareTo(tb.totalCredit));
        assertEquals(2, tb.rows.size());
    }
}
