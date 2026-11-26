package com.matrixai;

import com.matrixai.controller.PosBillingController;
import com.matrixai.entity.Batch;
import com.matrixai.entity.Product;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("POS Billing UI & Workflow - Cart & Calculation Tests")
public class PosBillingUiAndWorkflowTest {

    @Test
    @DisplayName("Verify CartLineModel calculations with MRP, Quantity, Discount %, GST % and Total Amount")
    void testCartLineModelCalculations() {
        Product product = new Product();
        product.setId("prod_1");
        product.setName("Paracetamol 500mg");
        product.setGstRate(BigDecimal.valueOf(12.0)); // 12% GST

        Batch batch = new Batch();
        batch.setId("b_1");
        batch.setBatchNumber("BATCH-001");
        batch.setCurrentStock(100);
        batch.setMrp(BigDecimal.valueOf(50.0));
        batch.setPurchasePrice(BigDecimal.valueOf(30.0));

        // Create line: 2 qty, MRP 50.00, Disc 0%, GST 12%
        // gross = 50 * 2 = 100.00
        // disc = 0
        // taxable = 100.00
        // tax = 12.00 (CGST 6.00, SGST 6.00)
        // total = 112.00
        PosBillingController.CartLineModel line = new PosBillingController.CartLineModel(
            product, batch, "Paracetamol 500mg", "BATCH-001", "12/27",
            100, 2, BigDecimal.valueOf(50.0), BigDecimal.ZERO, BigDecimal.valueOf(12.0)
        );

        assertEquals(2, line.getQuantity());
        assertEquals(0, BigDecimal.valueOf(50.0).compareTo(line.getMrp()));
        assertEquals(0, BigDecimal.valueOf(100.0).compareTo(line.taxableAmount));
        assertEquals(0, BigDecimal.valueOf(6.0).compareTo(line.cgst));
        assertEquals(0, BigDecimal.valueOf(6.0).compareTo(line.sgst));
        assertEquals(0, BigDecimal.valueOf(112.0).compareTo(line.getTotalAmount()));
        assertEquals(100, line.getAvailableStock());

        // Test editing quantity: change qty to 4
        // gross = 50 * 4 = 200.00
        // disc = 0
        // taxable = 200.00
        // tax = 24.00 (CGST 12.00, SGST 12.00)
        // total = 224.00
        line.setQuantity(4);
        assertEquals(4, line.getQuantity());
        assertEquals(0, BigDecimal.valueOf(200.0).compareTo(line.taxableAmount));
        assertEquals(0, BigDecimal.valueOf(12.0).compareTo(line.cgst));
        assertEquals(0, BigDecimal.valueOf(12.0).compareTo(line.sgst));
        assertEquals(0, BigDecimal.valueOf(224.0).compareTo(line.getTotalAmount()));

        // Test editing discount: change discount to 10%
        // gross = 50 * 4 = 200.00
        // disc = 20.00
        // taxable = 180.00
        // tax = 180 * 12% = 21.60 (CGST 10.80, SGST 10.80)
        // total = 201.60
        line.setDiscountPercent(BigDecimal.valueOf(10.0));
        assertEquals(0, BigDecimal.valueOf(10.0).compareTo(line.getDiscountPercent()));
        assertEquals(0, BigDecimal.valueOf(180.0).compareTo(line.taxableAmount));
        assertEquals(0, BigDecimal.valueOf(10.80).compareTo(line.cgst));
        assertEquals(0, BigDecimal.valueOf(10.80).compareTo(line.sgst));
        assertEquals(0, BigDecimal.valueOf(201.60).compareTo(line.getTotalAmount()));

        // Effective unit rate = taxable / qty = 180 / 4 = 45.00
        assertEquals(0, BigDecimal.valueOf(45.0).compareTo(line.getRate()));
    }

    @Test
    @DisplayName("Verify Stock Limit & Available Stock Preservation")
    void testStockPreservationAndLimit() {
        Product product = new Product();
        product.setId("prod_2");
        product.setName("Azithromycin 500mg");
        product.setGstRate(BigDecimal.valueOf(18.0));

        Batch batch = new Batch();
        batch.setId("b_2");
        batch.setBatchNumber("AZI-999");
        batch.setCurrentStock(15);
        batch.setMrp(BigDecimal.valueOf(120.0));

        PosBillingController.CartLineModel line = new PosBillingController.CartLineModel(
            product, batch, "Azithromycin 500mg", "AZI-999", "08/28",
            15, 1, BigDecimal.valueOf(120.0), BigDecimal.ZERO, BigDecimal.valueOf(18.0)
        );

        // Available stock is strictly retained internally for validation
        assertEquals(15, line.getAvailableStock());
        assertTrue(line.getQuantity() <= line.getAvailableStock());

        // Update quantity within bounds
        line.setQuantity(15);
        assertEquals(15, line.getQuantity());
        assertTrue(line.getQuantity() <= line.getAvailableStock());
    }

    @Test
    @DisplayName("Verify SearchResultModel encapsulates stock without public UI exposure")
    void testSearchResultModelStockIntegrity() {
        Product product = new Product();
        product.setId("prod_3");
        product.setName("Amoxicillin 250mg");

        Batch batch = new Batch();
        batch.setId("b_3");
        batch.setBatchNumber("AMX-404");
        batch.setCurrentStock(50);
        batch.setMrp(BigDecimal.valueOf(85.0));

        PosBillingController.SearchResultModel model = new PosBillingController.SearchResultModel(
            product, batch, "Amoxicillin 250mg", "Capsule", "AMX-404", "05/27",
            50, BigDecimal.valueOf(85.0), "Rack-A1"
        );

        assertEquals("Amoxicillin 250mg", model.getProductName());
        assertEquals("Capsule", model.getDosageForm());
        assertEquals("AMX-404", model.getBatchNumber());
        assertEquals(50, model.getCurrentStock()); // internal inventory available for validation
        assertEquals(0, BigDecimal.valueOf(85.0).compareTo(model.getMrp()));
        assertEquals("Rack-A1", model.getRackLocation());
    }
}
