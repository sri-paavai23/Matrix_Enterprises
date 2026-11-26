package com.matrixai;

import com.matrixai.entity.*;
import com.matrixai.repository.*;
import com.matrixai.service.PosBillingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@DisplayName("POS Billing & Schedule H1 Statutory Compliance Tests")
public class PosScheduleH1ComplianceTest {

    @Test
    @DisplayName("Block POS sale when Schedule H1 drug is in cart and Doctor Name/Reg is missing")
    void testScheduleH1PrescriberMandate() {
        BatchRepository batchRepo = Mockito.mock(BatchRepository.class);
        FinancialYearRepository fyRepo = Mockito.mock(FinancialYearRepository.class);

        PosBillingService service = new PosBillingService();
        ReflectionTestUtils.setField(service, "batchRepository", batchRepo);
        ReflectionTestUtils.setField(service, "financialYearRepository", fyRepo);

        FinancialYear fy = new FinancialYear();
        fy.setId("fy_1");
        fy.setName("FY 2026-27");
        fy.setActive(true);
        fy.setClosed(false);
        fy.setStartDate(LocalDateTime.now().minusMonths(6));
        fy.setEndDate(LocalDateTime.now().plusMonths(6));

        when(fyRepo.findByIsActiveTrue()).thenReturn(Optional.of(fy));
        when(fyRepo.findById("fy_1")).thenReturn(Optional.of(fy));

        Product h1Product = new Product();
        h1Product.setId("prod_alprazolam");
        h1Product.setName("Alprazolam 0.5mg");
        h1Product.setScheduleH1(true); // Statutory Schedule H1 Drug

        Batch batch = new Batch();
        batch.setId("b_alp_1");
        batch.setProduct(h1Product);
        batch.setBatchNumber("ALP-991");
        batch.setCurrentStock(50);
        batch.setExpiryDate(LocalDateTime.now().plusMonths(12));
        batch.setMrp(java.math.BigDecimal.valueOf(45.0));
        batch.setPurchasePrice(java.math.BigDecimal.valueOf(25.0));
        when(batchRepo.findById("b_alp_1")).thenReturn(Optional.of(batch));

        PosBillingService.SaleRequestDto request = new PosBillingService.SaleRequestDto();
        request.financialYearId = "fy_1";
        request.items.add(new PosBillingService.CartItemDto("b_alp_1", 10, java.math.BigDecimal.valueOf(45.0), java.math.BigDecimal.valueOf(25.0)));
        request.totalAmount = java.math.BigDecimal.valueOf(450.0);
        request.totalTax = java.math.BigDecimal.valueOf(54.0);
        request.newDoctorName = "";
        request.newDoctorRegNo = "";

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> {
            service.processSale(request, "usr_1", "Cashier A", "CASHIER");
        });

        assertTrue(ex.getMessage().contains("SCHEDULE H1 COMPLIANCE") || ex.getMessage().contains("Schedule H1"),
                "Error message must indicate Schedule H1 prescription requirement: " + ex.getMessage());
    }

    @Test
    @DisplayName("Block POS sale when batch is expired")
    void testExpiredBatchRejection() {
        BatchRepository batchRepo = Mockito.mock(BatchRepository.class);
        FinancialYearRepository fyRepo = Mockito.mock(FinancialYearRepository.class);

        PosBillingService service = new PosBillingService();
        ReflectionTestUtils.setField(service, "batchRepository", batchRepo);
        ReflectionTestUtils.setField(service, "financialYearRepository", fyRepo);

        FinancialYear fy = new FinancialYear();
        fy.setId("fy_1");
        fy.setActive(true);
        fy.setClosed(false);
        fy.setStartDate(LocalDateTime.now().minusMonths(6));
        fy.setEndDate(LocalDateTime.now().plusMonths(6));

        when(fyRepo.findByIsActiveTrue()).thenReturn(Optional.of(fy));
        when(fyRepo.findById("fy_1")).thenReturn(Optional.of(fy));

        Product p = new Product();
        p.setId("p_exp");
        p.setName("Cough Syrup");
        p.setScheduleH1(false);

        Batch expiredBatch = new Batch();
        expiredBatch.setId("b_expired");
        expiredBatch.setProduct(p);
        expiredBatch.setCurrentStock(10);
        expiredBatch.setExpiryDate(LocalDateTime.now().minusDays(5));
        when(batchRepo.findById("b_expired")).thenReturn(Optional.of(expiredBatch));

        PosBillingService.SaleRequestDto request = new PosBillingService.SaleRequestDto();
        request.financialYearId = "fy_1";
        request.items.add(new PosBillingService.CartItemDto("b_expired", 1, java.math.BigDecimal.valueOf(100.0), java.math.BigDecimal.valueOf(60.0)));
        request.totalAmount = java.math.BigDecimal.valueOf(100.0);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> {
            service.processSale(request, "usr_1", "Cashier A", "CASHIER");
        });

        assertTrue(ex.getMessage().contains("EXPIRED") || ex.getMessage().contains("expired"),
                "Must reject expired batch: " + ex.getMessage());
    }
}
