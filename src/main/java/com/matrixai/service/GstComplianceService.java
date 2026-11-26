package com.matrixai.service;

import com.matrixai.entity.*;
import com.matrixai.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
public class GstComplianceService {

    public static final String HOME_STATE_CODE = "33"; // Tamil Nadu
    private static final Pattern GSTIN_PATTERN = Pattern.compile("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$");

    private final SaleRepository saleRepository;
    private final PurchaseRepository purchaseRepository;

    @Autowired(required = false)
    private com.matrixai.security.UserSession userSession;

    private void checkAdminAccess() {
        if (userSession != null && userSession.isStaff()) {
            throw new SecurityException("ACCESS DENIED: Staff role is not authorized to generate statutory GST reports or tax registers.");
        }
    }

    @Autowired
    public GstComplianceService(SaleRepository saleRepository,
                                PurchaseRepository purchaseRepository) {
        this.saleRepository = saleRepository;
        this.purchaseRepository = purchaseRepository;
    }

    public GstComplianceService(SaleRepository saleRepository,
                                SaleItemRepository saleItemRepository,
                                PurchaseRepository purchaseRepository,
                                PurchaseItemRepository purchaseItemRepository,
                                BusinessSettingsRepository businessSettingsRepository) {
        this(saleRepository, purchaseRepository);
    }

    public boolean isValidGstin(String gstin) {
        if (gstin == null || gstin.trim().isEmpty()) return false;
        return GSTIN_PATTERN.matcher(gstin.trim().toUpperCase()).matches();
    }

    public String extractStateCode(String gstin) {
        if (gstin != null && gstin.trim().length() >= 2) {
            return gstin.trim().substring(0, 2);
        }
        return HOME_STATE_CODE;
    }

    public boolean isIntraState(String customerGstin) {
        if (customerGstin == null || customerGstin.trim().isEmpty()) {
            return true; // Default retail consumer in pharmacy is local intra-state
        }
        return extractStateCode(customerGstin).equals(HOME_STATE_CODE);
    }

    /**
     * Calculates tax breakup based on supply location and GST rate.
     */
    public TaxBreakup calculateTax(BigDecimal taxableAmount, BigDecimal gstRate, boolean isIntraState) {
        BigDecimal hundred = BigDecimal.valueOf(100);
        BigDecimal totalTax = taxableAmount.multiply(gstRate).divide(hundred, 2, RoundingMode.HALF_UP);

        if (isIntraState) {
            BigDecimal halfRate = gstRate.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
            BigDecimal halfTax = totalTax.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
            return new TaxBreakup(taxableAmount, halfRate, halfTax, halfRate, halfTax, BigDecimal.ZERO, BigDecimal.ZERO, totalTax);
        } else {
            return new TaxBreakup(taxableAmount, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, gstRate, totalTax, totalTax);
        }
    }

    /**
     * GSTR-1 Summary Report
     */
    public Gstr1Report generateGstr1(LocalDateTime fromDate, LocalDateTime toDate) {
        checkAdminAccess();
        List<Sale> sales = saleRepository.findAll().stream()
            .filter(s -> !s.getCreatedAt().isBefore(fromDate) && !s.getCreatedAt().isAfter(toDate))
            .filter(s -> !"CANCELLED".equalsIgnoreCase(s.getStatus()))
            .toList();

        BigDecimal b2bTaxable = BigDecimal.ZERO;
        BigDecimal b2bCgst = BigDecimal.ZERO;
        BigDecimal b2bSgst = BigDecimal.ZERO;
        BigDecimal b2bIgst = BigDecimal.ZERO;
        int b2bCount = 0;

        BigDecimal b2cTaxable = BigDecimal.ZERO;
        BigDecimal b2cCgst = BigDecimal.ZERO;
        BigDecimal b2cSgst = BigDecimal.ZERO;
        BigDecimal b2cIgst = BigDecimal.ZERO;
        int b2cCount = 0;

        Map<String, HsnSummaryRow> hsnMap = new LinkedHashMap<>();

        for (Sale sale : sales) {
            boolean hasGstin = sale.getCustomer() != null && isValidGstin(sale.getCustomer().getGstin());
            if (hasGstin) {
                b2bCount++;
                b2bTaxable = b2bTaxable.add(sale.getSubtotal());
                b2bCgst = b2bCgst.add(sale.getCgst());
                b2bSgst = b2bSgst.add(sale.getSgst());
                b2bIgst = b2bIgst.add(sale.getIgst() != null ? sale.getIgst() : BigDecimal.ZERO);
            } else {
                b2cCount++;
                b2cTaxable = b2cTaxable.add(sale.getSubtotal());
                b2cCgst = b2cCgst.add(sale.getCgst());
                b2cSgst = b2cSgst.add(sale.getSgst());
                b2cIgst = b2cIgst.add(sale.getIgst() != null ? sale.getIgst() : BigDecimal.ZERO);
            }

            // HSN breakdown
            for (SaleItem item : sale.getItems()) {
                String hsn = (item.getProduct() != null && item.getProduct().getHsnCode() != null)
                    ? item.getProduct().getHsnCode()
                    : "3004"; // Default Medicaments HSN

                HsnSummaryRow row = hsnMap.computeIfAbsent(hsn, k -> new HsnSummaryRow(k, "Medicaments / Pharma", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
                row.totalQty = row.totalQty.add(BigDecimal.valueOf(item.getQuantity()));
                row.taxableValue = row.taxableValue.add(item.getTaxableAmount());
                row.cgst = row.cgst.add(item.getCgst());
                row.sgst = row.sgst.add(item.getSgst());
                row.igst = row.igst.add(item.getIgst() != null ? item.getIgst() : BigDecimal.ZERO);
            }
        }

        String firstInvoice = sales.isEmpty() ? "N/A" : sales.get(0).getInvoiceNumber();
        String lastInvoice = sales.isEmpty() ? "N/A" : sales.get(sales.size() - 1).getInvoiceNumber();

        return new Gstr1Report(
            b2bCount, b2bTaxable, b2bCgst, b2bSgst, b2bIgst,
            b2cCount, b2cTaxable, b2cCgst, b2cSgst, b2cIgst,
            new ArrayList<>(hsnMap.values()),
            firstInvoice, lastInvoice, sales.size()
        );
    }

    /**
     * GSTR-3B Summary Report
     */
    public Gstr3bReport generateGstr3b(LocalDateTime fromDate, LocalDateTime toDate) {
        checkAdminAccess();
        // Outward Supplies (Sales)
        List<Sale> sales = saleRepository.findAll().stream()
            .filter(s -> !s.getCreatedAt().isBefore(fromDate) && !s.getCreatedAt().isAfter(toDate))
            .filter(s -> !"CANCELLED".equalsIgnoreCase(s.getStatus()))
            .toList();

        BigDecimal outwardTaxable = BigDecimal.ZERO;
        BigDecimal outwardCgst = BigDecimal.ZERO;
        BigDecimal outwardSgst = BigDecimal.ZERO;
        BigDecimal outwardIgst = BigDecimal.ZERO;

        for (Sale sale : sales) {
            outwardTaxable = outwardTaxable.add(sale.getSubtotal());
            outwardCgst = outwardCgst.add(sale.getCgst());
            outwardSgst = outwardSgst.add(sale.getSgst());
            outwardIgst = outwardIgst.add(sale.getIgst() != null ? sale.getIgst() : BigDecimal.ZERO);
        }

        // Inward Supplies / ITC (Purchases)
        List<Purchase> purchases = purchaseRepository.findAll().stream()
            .filter(p -> p.getInvoiceDate() != null && !p.getInvoiceDate().isBefore(fromDate.toLocalDate()) && !p.getInvoiceDate().isAfter(toDate.toLocalDate()))
            .filter(p -> !"CANCELLED".equalsIgnoreCase(p.getStatus()))
            .toList();

        BigDecimal itcTaxable = BigDecimal.ZERO;
        BigDecimal itcCgst = BigDecimal.ZERO;
        BigDecimal itcSgst = BigDecimal.ZERO;
        BigDecimal itcIgst = BigDecimal.ZERO;

        for (Purchase purchase : purchases) {
            itcTaxable = itcTaxable.add(purchase.getSubtotal());
            itcCgst = itcCgst.add(purchase.getCgst());
            itcSgst = itcSgst.add(purchase.getSgst());
            itcIgst = itcIgst.add(purchase.getIgst() != null ? purchase.getIgst() : BigDecimal.ZERO);
        }

        // Net Tax Liability
        BigDecimal netCgstPayable = outwardCgst.subtract(itcCgst).max(BigDecimal.ZERO);
        BigDecimal netSgstPayable = outwardSgst.subtract(itcSgst).max(BigDecimal.ZERO);
        BigDecimal netIgstPayable = outwardIgst.subtract(itcIgst).max(BigDecimal.ZERO);
        BigDecimal totalNetPayable = netCgstPayable.add(netSgstPayable).add(netIgstPayable);

        return new Gstr3bReport(
            outwardTaxable, outwardCgst, outwardSgst, outwardIgst,
            itcTaxable, itcCgst, itcSgst, itcIgst,
            netCgstPayable, netSgstPayable, netIgstPayable, totalNetPayable
        );
    }

    /**
     * Detailed Sales Tax Register (Outward Supplies Register)
     */
    public List<SalesTaxRegisterRow> generateSalesTaxRegister(LocalDateTime fromDate, LocalDateTime toDate) {
        checkAdminAccess();
        List<Sale> sales = saleRepository.findAll().stream()
            .filter(s -> !s.getCreatedAt().isBefore(fromDate) && !s.getCreatedAt().isAfter(toDate))
            .filter(s -> !"CANCELLED".equalsIgnoreCase(s.getStatus()))
            .sorted(Comparator.comparing(Sale::getCreatedAt))
            .toList();

        List<SalesTaxRegisterRow> rows = new ArrayList<>();
        for (Sale s : sales) {
            String custName = (s.getCustomer() != null && s.getCustomer().getName() != null) ? s.getCustomer().getName() : "Retail Customer";
            String gstin = (s.getCustomer() != null && s.getCustomer().getGstin() != null) ? s.getCustomer().getGstin().trim() : "";
            boolean isB2B = isValidGstin(gstin);
            String pos = isB2B ? extractStateCode(gstin) + "-State" : HOME_STATE_CODE + "-Tamil Nadu";
            BigDecimal taxable = s.getSubtotal();
            BigDecimal cgst = s.getCgst();
            BigDecimal sgst = s.getSgst();
            BigDecimal igst = s.getIgst() != null ? s.getIgst() : BigDecimal.ZERO;
            BigDecimal totalTax = cgst.add(sgst).add(igst);

            rows.add(new SalesTaxRegisterRow(
                s.getInvoiceNumber(),
                s.getCreatedAt(),
                custName,
                gstin,
                pos,
                isB2B ? "B2B" : "B2C",
                taxable,
                cgst,
                sgst,
                igst,
                totalTax,
                s.getTotalAmount(),
                s.getPaymentMode()
            ));
        }
        return rows;
    }

    /**
     * Detailed Purchase Tax Register (Inward Supplies / ITC Register)
     */
    public List<PurchaseTaxRegisterRow> generatePurchaseTaxRegister(LocalDateTime fromDate, LocalDateTime toDate) {
        checkAdminAccess();
        List<Purchase> purchases = purchaseRepository.findAll().stream()
            .filter(p -> p.getDate() != null && !p.getDate().isBefore(fromDate) && !p.getDate().isAfter(toDate))
            .filter(p -> !"CANCELLED".equalsIgnoreCase(p.getStatus()))
            .sorted(Comparator.comparing(Purchase::getDate))
            .toList();

        List<PurchaseTaxRegisterRow> rows = new ArrayList<>();
        for (Purchase p : purchases) {
            String vName = (p.getVendor() != null && p.getVendor().getCompanyName() != null) ? p.getVendor().getCompanyName() : "Vendor";
            String vGstin = (p.getVendor() != null && p.getVendor().getGstin() != null) ? p.getVendor().getGstin().trim() : "";
            String stateCode = extractStateCode(vGstin);
            boolean isIntra = HOME_STATE_CODE.equals(stateCode);

            BigDecimal taxable = p.getSubtotal();
            BigDecimal cgst = p.getCgst();
            BigDecimal sgst = p.getSgst();
            BigDecimal igst = p.getIgst() != null ? p.getIgst() : BigDecimal.ZERO;
            BigDecimal totalTax = cgst.add(sgst).add(igst);

            rows.add(new PurchaseTaxRegisterRow(
                p.getInvoiceNumber(),
                p.getDate(),
                vName,
                vGstin,
                stateCode + (isIntra ? "-Tamil Nadu" : "-Other"),
                isIntra ? "Intra-State" : "Inter-State",
                taxable,
                cgst,
                sgst,
                igst,
                totalTax,
                p.getTotalAmount(),
                "Eligible"
            ));
        }
        return rows;
    }

    public static class SalesTaxRegisterRow {
        public final String invoiceNumber;
        public final LocalDateTime invoiceDate;
        public final String customerName;
        public final String customerGstin;
        public final String placeOfSupply;
        public final String supplyType;
        public final BigDecimal taxableValue;
        public final BigDecimal cgstAmount;
        public final BigDecimal sgstAmount;
        public final BigDecimal igstAmount;
        public final BigDecimal totalTax;
        public final BigDecimal invoiceTotal;
        public final String paymentMode;

        public SalesTaxRegisterRow(String invoiceNumber, LocalDateTime invoiceDate, String customerName,
                                   String customerGstin, String placeOfSupply, String supplyType,
                                   BigDecimal taxableValue, BigDecimal cgstAmount, BigDecimal sgstAmount,
                                   BigDecimal igstAmount, BigDecimal totalTax, BigDecimal invoiceTotal,
                                   String paymentMode) {
            this.invoiceNumber = invoiceNumber;
            this.invoiceDate = invoiceDate;
            this.customerName = customerName;
            this.customerGstin = customerGstin;
            this.placeOfSupply = placeOfSupply;
            this.supplyType = supplyType;
            this.taxableValue = taxableValue;
            this.cgstAmount = cgstAmount;
            this.sgstAmount = sgstAmount;
            this.igstAmount = igstAmount;
            this.totalTax = totalTax;
            this.invoiceTotal = invoiceTotal;
            this.paymentMode = paymentMode;
        }

        public String getInvoiceNumber() { return invoiceNumber; }
        public LocalDateTime getInvoiceDate() { return invoiceDate; }
        public String getCustomerName() { return customerName; }
        public String getCustomerGstin() { return customerGstin; }
        public String getPlaceOfSupply() { return placeOfSupply; }
        public String getSupplyType() { return supplyType; }
        public BigDecimal getTaxableValue() { return taxableValue; }
        public BigDecimal getCgstAmount() { return cgstAmount; }
        public BigDecimal getSgstAmount() { return sgstAmount; }
        public BigDecimal getIgstAmount() { return igstAmount; }
        public BigDecimal getTotalTax() { return totalTax; }
        public BigDecimal getInvoiceTotal() { return invoiceTotal; }
        public String getPaymentMode() { return paymentMode; }
    }

    public static class PurchaseTaxRegisterRow {
        public final String billNumber;
        public final LocalDateTime billDate;
        public final String vendorName;
        public final String vendorGstin;
        public final String placeOfSupply;
        public final String supplyType;
        public final BigDecimal taxableValue;
        public final BigDecimal inputCgst;
        public final BigDecimal inputSgst;
        public final BigDecimal inputIgst;
        public final BigDecimal totalTax;
        public final BigDecimal billTotal;
        public final String itcEligibility;

        public PurchaseTaxRegisterRow(String billNumber, LocalDateTime billDate, String vendorName,
                                      String vendorGstin, String placeOfSupply, String supplyType,
                                      BigDecimal taxableValue, BigDecimal inputCgst, BigDecimal inputSgst,
                                      BigDecimal inputIgst, BigDecimal totalTax, BigDecimal billTotal,
                                      String itcEligibility) {
            this.billNumber = billNumber;
            this.billDate = billDate;
            this.vendorName = vendorName;
            this.vendorGstin = vendorGstin;
            this.placeOfSupply = placeOfSupply;
            this.supplyType = supplyType;
            this.taxableValue = taxableValue;
            this.inputCgst = inputCgst;
            this.inputSgst = inputSgst;
            this.inputIgst = inputIgst;
            this.totalTax = totalTax;
            this.billTotal = billTotal;
            this.itcEligibility = itcEligibility;
        }

        public String getBillNumber() { return billNumber; }
        public LocalDateTime getBillDate() { return billDate; }
        public String getVendorName() { return vendorName; }
        public String getVendorGstin() { return vendorGstin; }
        public String getPlaceOfSupply() { return placeOfSupply; }
        public String getSupplyType() { return supplyType; }
        public BigDecimal getTaxableValue() { return taxableValue; }
        public BigDecimal getInputCgst() { return inputCgst; }
        public BigDecimal getInputSgst() { return inputSgst; }
        public BigDecimal getInputIgst() { return inputIgst; }
        public BigDecimal getTotalTax() { return totalTax; }
        public BigDecimal getBillTotal() { return billTotal; }
        public String getItcEligibility() { return itcEligibility; }
    }

    public static class TaxBreakup {
        public final BigDecimal taxableAmount;
        public final BigDecimal cgstRate;
        public final BigDecimal cgstAmount;
        public final BigDecimal sgstRate;
        public final BigDecimal sgstAmount;
        public final BigDecimal igstRate;
        public final BigDecimal igstAmount;
        public final BigDecimal totalTax;

        public TaxBreakup(BigDecimal taxableAmount, BigDecimal cgstRate, BigDecimal cgstAmount,
                          BigDecimal sgstRate, BigDecimal sgstAmount, BigDecimal igstRate,
                          BigDecimal igstAmount, BigDecimal totalTax) {
            this.taxableAmount = taxableAmount;
            this.cgstRate = cgstRate;
            this.cgstAmount = cgstAmount;
            this.sgstRate = sgstRate;
            this.sgstAmount = sgstAmount;
            this.igstRate = igstRate;
            this.igstAmount = igstAmount;
            this.totalTax = totalTax;
        }
    }

    public static class HsnSummaryRow {
        public String hsnCode;
        public String description;
        public BigDecimal totalQty;
        public BigDecimal taxableValue;
        public BigDecimal cgst;
        public BigDecimal sgst;
        public BigDecimal igst;

        public HsnSummaryRow(String hsnCode, String description, BigDecimal totalQty,
                             BigDecimal taxableValue, BigDecimal cgst, BigDecimal sgst, BigDecimal igst) {
            this.hsnCode = hsnCode;
            this.description = description;
            this.totalQty = totalQty;
            this.taxableValue = taxableValue;
            this.cgst = cgst;
            this.sgst = sgst;
            this.igst = igst;
        }

        public String getHsnCode() { return hsnCode; }
        public String getDescription() { return description; }
        public BigDecimal getTotalQty() { return totalQty; }
        public BigDecimal getTaxableValue() { return taxableValue; }
        public BigDecimal getCgst() { return cgst; }
        public BigDecimal getSgst() { return sgst; }
        public BigDecimal getIgst() { return igst; }
    }

    public static class Gstr1Report {
        public final int b2bCount;
        public final BigDecimal b2bTaxable;
        public final BigDecimal b2bCgst;
        public final BigDecimal b2bSgst;
        public final BigDecimal b2bIgst;
        public final int b2cCount;
        public final BigDecimal b2cTaxable;
        public final BigDecimal b2cCgst;
        public final BigDecimal b2cSgst;
        public final BigDecimal b2cIgst;
        public final List<HsnSummaryRow> hsnSummaries;
        public final String fromInvoice;
        public final String toInvoice;
        public final int totalDocuments;

        public Gstr1Report(int b2bCount, BigDecimal b2bTaxable, BigDecimal b2bCgst, BigDecimal b2bSgst, BigDecimal b2bIgst,
                           int b2cCount, BigDecimal b2cTaxable, BigDecimal b2cCgst, BigDecimal b2cSgst, BigDecimal b2cIgst,
                           List<HsnSummaryRow> hsnSummaries, String fromInvoice, String toInvoice, int totalDocuments) {
            this.b2bCount = b2bCount;
            this.b2bTaxable = b2bTaxable;
            this.b2bCgst = b2bCgst;
            this.b2bSgst = b2bSgst;
            this.b2bIgst = b2bIgst;
            this.b2cCount = b2cCount;
            this.b2cTaxable = b2cTaxable;
            this.b2cCgst = b2cCgst;
            this.b2cSgst = b2cSgst;
            this.b2cIgst = b2cIgst;
            this.hsnSummaries = hsnSummaries;
            this.fromInvoice = fromInvoice;
            this.toInvoice = toInvoice;
            this.totalDocuments = totalDocuments;
        }
    }

    public static class Gstr3bReport {
        public final BigDecimal outwardTaxable;
        public final BigDecimal outwardCgst;
        public final BigDecimal outwardSgst;
        public final BigDecimal outwardIgst;
        public final BigDecimal itcTaxable;
        public final BigDecimal itcCgst;
        public final BigDecimal itcSgst;
        public final BigDecimal itcIgst;
        public final BigDecimal netCgstPayable;
        public final BigDecimal netSgstPayable;
        public final BigDecimal netIgstPayable;
        public final BigDecimal totalNetPayable;

        public Gstr3bReport(BigDecimal outwardTaxable, BigDecimal outwardCgst, BigDecimal outwardSgst, BigDecimal outwardIgst,
                            BigDecimal itcTaxable, BigDecimal itcCgst, BigDecimal itcSgst, BigDecimal itcIgst,
                            BigDecimal netCgstPayable, BigDecimal netSgstPayable, BigDecimal netIgstPayable, BigDecimal totalNetPayable) {
            this.outwardTaxable = outwardTaxable;
            this.outwardCgst = outwardCgst;
            this.outwardSgst = outwardSgst;
            this.outwardIgst = outwardIgst;
            this.itcTaxable = itcTaxable;
            this.itcCgst = itcCgst;
            this.itcSgst = itcSgst;
            this.itcIgst = itcIgst;
            this.netCgstPayable = netCgstPayable;
            this.netSgstPayable = netSgstPayable;
            this.netIgstPayable = netIgstPayable;
            this.totalNetPayable = totalNetPayable;
        }
    }
}

