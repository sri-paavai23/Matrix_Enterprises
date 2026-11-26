package com.matrixai;

import com.matrixai.service.GstComplianceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("GST & Statutory Tax Engine Unit Tests")
public class GstComplianceServiceTest {

    private GstComplianceService gstService;

    @BeforeEach
    void setUp() {
        gstService = new GstComplianceService(null, null, null, null, null);
    }

    @Test
    @DisplayName("Validate Tamil Nadu GSTIN pattern format")
    void testGstinValidation() {
        assertTrue(gstService.isValidGstin("33AABCU9603R1ZM"), "Valid Tamil Nadu GSTIN should pass");
        assertTrue(gstService.isValidGstin("29ABCDE1234F1Z5"), "Valid Karnataka GSTIN should pass");
        assertFalse(gstService.isValidGstin("33INVALIDGSTIN"), "Invalid character count should fail");
        assertFalse(gstService.isValidGstin(null), "Null GSTIN should return false");
        assertFalse(gstService.isValidGstin(""), "Empty GSTIN should return false");
    }

    @Test
    @DisplayName("Determine Intra-State vs Inter-State supply correctly for Home State 33")
    void testIntraVsInterState() {
        assertTrue(gstService.isIntraState("33AABCU9603R1ZM"), "State 33 is intra-state");
        assertTrue(gstService.isIntraState(null), "Unregistered consumer defaults to intra-state");
        assertFalse(gstService.isIntraState("29ABCDE1234F1Z5"), "State 29 is inter-state");
        assertFalse(gstService.isIntraState("07AAAAA0000A1Z5"), "State 07 is inter-state");
    }

    @Test
    @DisplayName("Calculate Intra-State Tax Split (50% CGST + 50% SGST, 0% IGST)")
    void testIntraStateTaxSplit() {
        BigDecimal taxable = new BigDecimal("1000.00");
        BigDecimal gstRate = new BigDecimal("12.00");

        GstComplianceService.TaxBreakup tax = gstService.calculateTax(taxable, gstRate, true);

        assertEquals(new BigDecimal("1000.00"), tax.taxableAmount);
        assertEquals(new BigDecimal("6.00"), tax.cgstRate);
        assertEquals(new BigDecimal("60.00"), tax.cgstAmount);
        assertEquals(new BigDecimal("6.00"), tax.sgstRate);
        assertEquals(new BigDecimal("60.00"), tax.sgstAmount);
        assertEquals(BigDecimal.ZERO, tax.igstAmount);
        assertEquals(new BigDecimal("120.00"), tax.totalTax);
    }

    @Test
    @DisplayName("Calculate Inter-State Tax (100% IGST, 0% CGST, 0% SGST)")
    void testInterStateTaxSplit() {
        BigDecimal taxable = new BigDecimal("500.00");
        BigDecimal gstRate = new BigDecimal("18.00");

        GstComplianceService.TaxBreakup tax = gstService.calculateTax(taxable, gstRate, false);

        assertEquals(new BigDecimal("500.00"), tax.taxableAmount);
        assertEquals(BigDecimal.ZERO, tax.cgstAmount);
        assertEquals(BigDecimal.ZERO, tax.sgstAmount);
        assertEquals(new BigDecimal("18.00"), tax.igstRate);
        assertEquals(new BigDecimal("90.00"), tax.igstAmount);
        assertEquals(new BigDecimal("90.00"), tax.totalTax);
    }
}

