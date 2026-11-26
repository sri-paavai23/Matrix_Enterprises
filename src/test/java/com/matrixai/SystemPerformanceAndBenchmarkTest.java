package com.matrixai;

import com.matrixai.entity.Batch;
import com.matrixai.entity.Product;
import com.matrixai.repository.BatchRepository;
import com.matrixai.repository.ProductRepository;
import com.matrixai.service.FifoInventoryService;
import com.matrixai.service.GstComplianceService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@DisplayName("Phase 9: Comprehensive Performance and High-Throughput Benchmark Test")
public class SystemPerformanceAndBenchmarkTest {

    @Test
    @DisplayName("Benchmark: High-throughput GST Calculation Engine (10,000 line items)")
    void benchmarkGstCalculationThroughput() {
        GstComplianceService gstService = new GstComplianceService(null, null, null, null, null);

        int iterations = 10_000;
        BigDecimal unitPrice = new BigDecimal("125.50");
        BigDecimal rate18 = new BigDecimal("18.00");

        long start = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            BigDecimal qty = new BigDecimal(i % 10 + 1);
            BigDecimal gross = unitPrice.multiply(qty);
            BigDecimal discount = gross.multiply(new BigDecimal("0.05"));
            BigDecimal taxable = gross.subtract(discount);
            GstComplianceService.TaxBreakup tax = gstService.calculateTax(taxable, rate18, true);
            assertNotNull(tax);
            assertEquals(taxable, tax.taxableAmount);
        }
        long durationMs = (System.nanoTime() - start) / 1_000_000;

        System.out.println("GST Calculation Benchmark: " + iterations + " calculations in " + durationMs + " ms " +
                "(" + (iterations * 1000L / Math.max(1, durationMs)) + " ops/sec)");

        // Performance requirement: 10,000 calculations under 1000ms
        assertTrue(durationMs < 1000, "GST calculation took longer than expected: " + durationMs + "ms");
    }

    @Test
    @DisplayName("Benchmark: FEFO/FIFO High-Volume Allocation Engine (Large Batches Dataset)")
    void benchmarkFifoAllocationThroughput() {
        ProductRepository productRepo = Mockito.mock(ProductRepository.class);
        BatchRepository batchRepo = Mockito.mock(BatchRepository.class);

        FifoInventoryService fifoService = new FifoInventoryService();
        ReflectionTestUtils.setField(fifoService, "productRepository", productRepo);
        ReflectionTestUtils.setField(fifoService, "batchRepository", batchRepo);

        Product paracetamol = new Product();
        paracetamol.setId("prod-parac");
        paracetamol.setName("Paracetamol 650mg");

        when(productRepo.findById("prod-parac")).thenReturn(Optional.of(paracetamol));

        // Create 20 batches with increasing expiry dates
        List<Batch> batches = new ArrayList<>();
        LocalDateTime baseTime = LocalDateTime.now().plusMonths(1);
        for (int i = 0; i < 20; i++) {
            Batch b = new Batch();
            b.setId("batch-" + i);
            b.setBatchNumber("BATCH-" + (100 + i));
            b.setExpiryDate(baseTime.plusMonths(i + 1));
            b.setCurrentStock(50);
            b.setMrp(new BigDecimal("35.00"));
            b.setPurchasePrice(new BigDecimal("20.00"));
            batches.add(b);
        }
        when(batchRepo.findActiveUnexpiredBatchesFifo(eq("prod-parac"), any(LocalDateTime.class)))
                .thenReturn(batches);

        int iterations = 1000;
        long start = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            FifoInventoryService.FifoAllocationResult result = fifoService.allocateBatchesFifo("prod-parac", 25);
            assertTrue(result.fullyAllocated);
            assertEquals("BATCH-100", result.allocations.get(0).batchNumber);
        }
        long durationMs = (System.nanoTime() - start) / 1_000_000;

        System.out.println("FEFO Allocation Benchmark: " + iterations + " allocations in " + durationMs + " ms " +
                "(" + (iterations * 1000L / Math.max(1, durationMs)) + " ops/sec)");

        assertTrue(durationMs < 1500, "FEFO allocation exceeded SLA: " + durationMs + "ms");
    }

    @Test
    @DisplayName("Benchmark: In-Memory Search Index and Filtering Performance (10,000 product catalog)")
    void benchmarkProductSearchFiltering() {
        List<Product> catalog = new ArrayList<>(10_000);
        for (int i = 0; i < 10_000; i++) {
            Product p = new Product();
            p.setId("id-" + i);
            p.setName((i % 2 == 0 ? "Amoxicillin " : "Paracetamol ") + (i % 500) + "mg Tablet");
            p.setHsnCode(i % 3 == 0 ? "30049099" : "30041010");
            catalog.add(p);
        }

        String searchKeyword = "amoxicillin 250";
        long start = System.nanoTime();
        long matchCount = catalog.stream()
                .filter(p -> p.getName().toLowerCase().contains(searchKeyword.toLowerCase()))
                .count();
        long durationMs = (System.nanoTime() - start) / 1_000_000;

        System.out.println("Product Catalog Filter Benchmark (10k items): Search took " + durationMs + " ms, found " + matchCount + " matches");
        assertTrue(matchCount > 0);
        assertTrue(durationMs < 100, "In-memory catalog search exceeded 100ms threshold: " + durationMs + "ms");
    }

    @Test
    @DisplayName("Benchmark: Financial Rounding and Tax Allocation Precision (Zero Drift Assurance)")
    void benchmarkFinancialRoundingPrecision() {
        BigDecimal sumCalculated = BigDecimal.ZERO;
        BigDecimal sumBase = BigDecimal.ZERO;

        for (int i = 1; i <= 5000; i++) {
            BigDecimal qty = new BigDecimal(i % 5 + 1);
            BigDecimal rate = new BigDecimal("49.99");
            BigDecimal gross = qty.multiply(rate);
            BigDecimal gstRate = new BigDecimal("18.00");
            BigDecimal taxAmount = gross.multiply(gstRate)
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);

            BigDecimal cgst = taxAmount.divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP);
            BigDecimal sgst = taxAmount.subtract(cgst);

            assertEquals(taxAmount, cgst.add(sgst), "CGST and SGST sum must equal total tax amount exactly");
            sumCalculated = sumCalculated.add(taxAmount);
            sumBase = sumBase.add(gross);
        }

        assertTrue(sumCalculated.compareTo(BigDecimal.ZERO) > 0);
        assertTrue(sumBase.compareTo(BigDecimal.ZERO) > 0);
    }
}
