package com.matrixai;

import com.matrixai.entity.*;
import com.matrixai.reporting.ExcelExportService;
import com.matrixai.repository.*;
import com.matrixai.service.GstComplianceService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@DisplayName("GST Registers & Excel Export Engine Tests")
public class GstTaxRegistersTest {

    @Test
    @DisplayName("Verify Sales Tax Register categorizes B2B vs B2C and calculates CGST/SGST/IGST accurately")
    void testSalesTaxRegisterGeneration() {
        SaleRepository saleRepo = Mockito.mock(SaleRepository.class);
        PurchaseRepository purchaseRepo = Mockito.mock(PurchaseRepository.class);

        GstComplianceService gstService = new GstComplianceService(saleRepo, null, purchaseRepo, null, null);

        Customer b2bCustomer = new Customer();
        b2bCustomer.setName("Apollo Hospital Pharmacy");
        b2bCustomer.setGstin("33AABCA1234D1ZP"); // Tamil Nadu B2B

        Customer b2cCustomer = new Customer();
        b2cCustomer.setName("Retail Walk-in");
        b2cCustomer.setGstin(""); // B2C

        LocalDateTime now = LocalDateTime.now();

        Sale b2bSale = new Sale();
        b2bSale.setId("s_b2b");
        b2bSale.setInvoiceNumber("INV-2026-0001");
        b2bSale.setCreatedAt(now);
        b2bSale.setCustomer(b2bCustomer);
        b2bSale.setTotalAmount(BigDecimal.valueOf(1120.0));
        b2bSale.setTotalTax(BigDecimal.valueOf(120.0));
        b2bSale.setPaymentMode("UPI");

        Sale b2cSale = new Sale();
        b2cSale.setId("s_b2c");
        b2cSale.setInvoiceNumber("INV-2026-0002");
        b2cSale.setCreatedAt(now);
        b2cSale.setCustomer(b2cCustomer);
        b2cSale.setTotalAmount(BigDecimal.valueOf(560.0));
        b2cSale.setTotalTax(BigDecimal.valueOf(60.0));
        b2cSale.setPaymentMode("CASH");

        when(saleRepo.findAll()).thenReturn(List.of(b2bSale, b2cSale));

        LocalDateTime from = now.minusDays(1);
        LocalDateTime to = now.plusDays(1);

        List<GstComplianceService.SalesTaxRegisterRow> register = gstService.generateSalesTaxRegister(from, to);

        assertEquals(2, register.size());

        // Row 1: B2B
        GstComplianceService.SalesTaxRegisterRow r1 = register.get(0);
        assertEquals("INV-2026-0001", r1.invoiceNumber);
        assertEquals("Apollo Hospital Pharmacy", r1.customerName);
        assertEquals("33AABCA1234D1ZP", r1.customerGstin);
        assertEquals("B2B", r1.supplyType);
        assertEquals(0, BigDecimal.valueOf(1000.0).compareTo(r1.taxableValue));
        assertEquals(0, BigDecimal.valueOf(60.0).compareTo(r1.cgstAmount));
        assertEquals(0, BigDecimal.valueOf(60.0).compareTo(r1.sgstAmount));
        assertEquals(0, BigDecimal.valueOf(120.0).compareTo(r1.totalTax));
        assertEquals(0, BigDecimal.valueOf(1120.0).compareTo(r1.invoiceTotal));

        // Row 2: B2C
        GstComplianceService.SalesTaxRegisterRow r2 = register.get(1);
        assertEquals("INV-2026-0002", r2.invoiceNumber);
        assertEquals("Retail Walk-in", r2.customerName);
        assertEquals("B2C", r2.supplyType);
        assertEquals(0, BigDecimal.valueOf(500.0).compareTo(r2.taxableValue));
        assertEquals(0, BigDecimal.valueOf(30.0).compareTo(r2.cgstAmount));
        assertEquals(0, BigDecimal.valueOf(30.0).compareTo(r2.sgstAmount));
        assertEquals(0, BigDecimal.valueOf(560.0).compareTo(r2.invoiceTotal));
    }

    @Test
    @DisplayName("Verify Purchase Tax Register tracks inward supplier ITC and classifies Intra vs Inter state")
    void testPurchaseTaxRegisterGeneration() {
        SaleRepository saleRepo = Mockito.mock(SaleRepository.class);
        PurchaseRepository purchaseRepo = Mockito.mock(PurchaseRepository.class);

        GstComplianceService gstService = new GstComplianceService(saleRepo, null, purchaseRepo, null, null);

        Vendor localVendor = new Vendor();
        localVendor.setCompanyName("MedIndia Distributors");
        localVendor.setGstin("33AABCM9999P1Z8"); // Tamil Nadu (Intra-state)

        Vendor interStateVendor = new Vendor();
        interStateVendor.setCompanyName("Karnataka Pharma Hub");
        interStateVendor.setGstin("29AAACK5555L1Z1"); // Karnataka (Inter-state)

        LocalDateTime now = LocalDateTime.now();

        Purchase p1 = new Purchase();
        p1.setId("p_1");
        p1.setInvoiceNumber("BILL-TN-101");
        p1.setDate(now);
        p1.setVendor(localVendor);
        p1.setTotalAmount(BigDecimal.valueOf(2240.0));

        Purchase p2 = new Purchase();
        p2.setId("p_2");
        p2.setInvoiceNumber("BILL-KA-202");
        p2.setDate(now);
        p2.setVendor(interStateVendor);
        p2.setTotalAmount(BigDecimal.valueOf(3360.0));

        when(purchaseRepo.findAll()).thenReturn(List.of(p1, p2));

        LocalDateTime from = now.minusDays(1);
        LocalDateTime to = now.plusDays(1);

        List<GstComplianceService.PurchaseTaxRegisterRow> register = gstService.generatePurchaseTaxRegister(from, to);

        assertEquals(2, register.size());

        // Row 1: Intra-state (CGST + SGST)
        GstComplianceService.PurchaseTaxRegisterRow r1 = register.get(0);
        assertEquals("BILL-TN-101", r1.billNumber);
        assertEquals("MedIndia Distributors", r1.vendorName);
        assertEquals("Intra-State", r1.supplyType);
        assertEquals(0, BigDecimal.valueOf(2000.0).compareTo(r1.taxableValue));
        assertEquals(0, BigDecimal.valueOf(120.0).compareTo(r1.inputCgst));
        assertEquals(0, BigDecimal.valueOf(120.0).compareTo(r1.inputSgst));
        assertEquals(0, BigDecimal.valueOf(240.0).compareTo(r1.totalTax));
        assertEquals("Eligible", r1.itcEligibility);

        // Row 2: Inter-state
        GstComplianceService.PurchaseTaxRegisterRow r2 = register.get(1);
        assertEquals("BILL-KA-202", r2.billNumber);
        assertEquals("Karnataka Pharma Hub", r2.vendorName);
        assertEquals("Inter-State", r2.supplyType);
        assertEquals(0, BigDecimal.valueOf(3000.0).compareTo(r2.taxableValue));
        assertEquals("Eligible", r2.itcEligibility);
    }

    @Test
    @DisplayName("Verify ExcelExportService generates valid XLSX bytes for Sales and Purchase registers")
    void testExcelExportGeneration() throws IOException {
        ExcelExportService exportService = new ExcelExportService();

        GstComplianceService.SalesTaxRegisterRow sRow = new GstComplianceService.SalesTaxRegisterRow(
            "INV-001", LocalDateTime.now(), "John Doe", "33AABCA1234D1ZP", "33-Tamil Nadu",
            "B2B", BigDecimal.valueOf(1000), BigDecimal.valueOf(60), BigDecimal.valueOf(60),
            BigDecimal.ZERO, BigDecimal.valueOf(120), BigDecimal.valueOf(1120), "CASH"
        );

        byte[] salesBytes = exportService.exportSalesTaxRegister(List.of(sRow));
        assertNotNull(salesBytes);
        assertTrue(salesBytes.length > 1000, "XLSX file must contain non-empty workbook structure");

        GstComplianceService.PurchaseTaxRegisterRow pRow = new GstComplianceService.PurchaseTaxRegisterRow(
            "BILL-001", LocalDateTime.now(), "Pharma Vendor", "33AABCM9999P1Z8", "33-Tamil Nadu",
            "Intra-State", BigDecimal.valueOf(2000), BigDecimal.valueOf(120), BigDecimal.valueOf(120),
            BigDecimal.ZERO, BigDecimal.valueOf(240), BigDecimal.valueOf(2240), "Eligible"
        );

        byte[] purBytes = exportService.exportPurchaseTaxRegister(List.of(pRow));
        assertNotNull(purBytes);
        assertTrue(purBytes.length > 1000, "XLSX file must contain non-empty workbook structure");
    }
}
