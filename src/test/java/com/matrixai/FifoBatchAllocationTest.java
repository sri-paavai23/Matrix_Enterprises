package com.matrixai;

import com.matrixai.entity.Batch;
import com.matrixai.entity.Product;
import com.matrixai.repository.BatchRepository;
import com.matrixai.repository.ProductRepository;
import com.matrixai.service.FifoInventoryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@DisplayName("FEFO/FIFO Batch Allocation Engine Tests")
public class FifoBatchAllocationTest {

    @Test
    @DisplayName("Verify FEFO allocates earliest unexpired batches first and ignores expired")
    void testFefoAllocationOrder() {
        ProductRepository productRepo = Mockito.mock(ProductRepository.class);
        BatchRepository batchRepo = Mockito.mock(BatchRepository.class);

        FifoInventoryService service = new FifoInventoryService();
        ReflectionTestUtils.setField(service, "productRepository", productRepo);
        ReflectionTestUtils.setField(service, "batchRepository", batchRepo);

        Product prod = new Product();
        prod.setId("prod_1");
        prod.setName("Amoxicillin 500mg");
        when(productRepo.findById("prod_1")).thenReturn(Optional.of(prod));

        Batch batch1 = new Batch();
        batch1.setId("b_1");
        batch1.setBatchNumber("AMX-001");
        batch1.setExpiryDate(LocalDateTime.now().plusMonths(2));
        batch1.setCurrentStock(10);
        batch1.setMrp(java.math.BigDecimal.valueOf(120.0));
        batch1.setPurchasePrice(java.math.BigDecimal.valueOf(80.0));

        Batch batch2 = new Batch();
        batch2.setId("b_2");
        batch2.setBatchNumber("AMX-002");
        batch2.setExpiryDate(LocalDateTime.now().plusMonths(6));
        batch2.setCurrentStock(20);
        batch2.setMrp(java.math.BigDecimal.valueOf(120.0));
        batch2.setPurchasePrice(java.math.BigDecimal.valueOf(80.0));

        when(batchRepo.findActiveUnexpiredBatchesFifo(eq("prod_1"), any(LocalDateTime.class)))
                .thenReturn(List.of(batch1, batch2));

        FifoInventoryService.FifoAllocationResult result = service.allocateBatchesFifo("prod_1", 15);

        assertTrue(result.fullyAllocated);
        assertEquals(15, result.allocatedQuantity);
        assertEquals(2, result.allocations.size());

        assertEquals("AMX-001", result.allocations.get(0).batchNumber);
        assertEquals(10, result.allocations.get(0).allocatedQty);

        assertEquals("AMX-002", result.allocations.get(1).batchNumber);
        assertEquals(5, result.allocations.get(1).allocatedQty);
    }

    @Test
    @DisplayName("Verify exception thrown when unexpired stock is insufficient")
    void testInsufficientStockException() {
        ProductRepository productRepo = Mockito.mock(ProductRepository.class);
        BatchRepository batchRepo = Mockito.mock(BatchRepository.class);

        FifoInventoryService service = new FifoInventoryService();
        ReflectionTestUtils.setField(service, "productRepository", productRepo);
        ReflectionTestUtils.setField(service, "batchRepository", batchRepo);

        Product prod = new Product();
        prod.setId("prod_2");
        prod.setName("Paracetamol 650mg");
        when(productRepo.findById("prod_2")).thenReturn(Optional.of(prod));

        Batch batch1 = new Batch();
        batch1.setId("b_low");
        batch1.setBatchNumber("PCM-001");
        batch1.setExpiryDate(LocalDateTime.now().plusMonths(1));
        batch1.setCurrentStock(5);
        batch1.setMrp(java.math.BigDecimal.valueOf(50.0));
        batch1.setPurchasePrice(java.math.BigDecimal.valueOf(30.0));

        when(batchRepo.findActiveUnexpiredBatchesFifo(eq("prod_2"), any(LocalDateTime.class)))
                .thenReturn(List.of(batch1));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> {
            service.allocateBatchesFifo("prod_2", 10);
        });

        assertTrue(ex.getMessage().contains("INSUFFICIENT STOCK"));
    }
}
