package com.matrixai.service;

import com.matrixai.entity.*;
import com.matrixai.repository.*;
import com.matrixai.security.AccessControlService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportService.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final AccessControlService accessControlService;
    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final CounterSaleRepository counterSaleRepository;
    private final CounterSaleItemRepository counterSaleItemRepository;
    private final PurchaseRepository purchaseRepository;
    private final PurchaseItemRepository purchaseItemRepository;
    private final BatchRepository batchRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final StockAdjustmentRepository stockAdjustmentRepository;
    private final SalesReturnRepository salesReturnRepository;

    public ReportService(AccessControlService accessControlService,
                         SaleRepository saleRepository,
                         SaleItemRepository saleItemRepository,
                         CounterSaleRepository counterSaleRepository,
                         CounterSaleItemRepository counterSaleItemRepository,
                         PurchaseRepository purchaseRepository,
                         PurchaseItemRepository purchaseItemRepository,
                         BatchRepository batchRepository,
                         ProductRepository productRepository,
                         CustomerRepository customerRepository,
                         StockAdjustmentRepository stockAdjustmentRepository,
                         SalesReturnRepository salesReturnRepository) {
        this.accessControlService = accessControlService;
        this.saleRepository = saleRepository;
        this.saleItemRepository = saleItemRepository;
        this.counterSaleRepository = counterSaleRepository;
        this.counterSaleItemRepository = counterSaleItemRepository;
        this.purchaseRepository = purchaseRepository;
        this.purchaseItemRepository = purchaseItemRepository;
        this.batchRepository = batchRepository;
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.stockAdjustmentRepository = stockAdjustmentRepository;
        this.salesReturnRepository = salesReturnRepository;
    }

    // =========================================================================
    // A. SALES REPORTS (ADMIN ONLY)
    // =========================================================================

    public static class SalesReportItem {
        public String date;
        public String invoiceNumber;
        public String customerName;
        public String doctorName;
        public String paymentMode;
        public BigDecimal totalTax;
        public BigDecimal totalProfit;
        public BigDecimal totalAmount;

        public SalesReportItem(String date, String invoiceNumber, String customerName, String doctorName,
                               String paymentMode, BigDecimal totalTax, BigDecimal totalProfit, BigDecimal totalAmount) {
            this.date = date;
            this.invoiceNumber = invoiceNumber;
            this.customerName = customerName;
            this.doctorName = doctorName;
            this.paymentMode = paymentMode;
            this.totalTax = totalTax;
            this.totalProfit = totalProfit;
            this.totalAmount = totalAmount;
        }

        public String getDate() { return date; }
        public String getInvoiceNumber() { return invoiceNumber; }
        public String getCustomerName() { return customerName; }
        public String getDoctorName() { return doctorName; }
        public String getPaymentMode() { return paymentMode; }
        public BigDecimal getTotalTax() { return totalTax; }
        public BigDecimal getTotalProfit() { return totalProfit; }
        public BigDecimal getTotalAmount() { return totalAmount; }
    }

    /**
     * Overall Sales Report:
     * Retrieves strictly from regular 'sale' table.
     * CRITICAL: Counter Sales are EXCLUDED!
     */
    @Transactional(readOnly = true)
    public List<SalesReportItem> getOverallSalesReport(LocalDateTime from, LocalDateTime to) {
        accessControlService.assertAdmin();
        List<Sale> sales = saleRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(from, to);
        List<SalesReportItem> items = new ArrayList<>();
        for (Sale s : sales) {
            String cust = s.getCustomer() != null ? s.getCustomer().getName() : "Regular Customer";
            String doc = s.getDoctor() != null ? s.getDoctor().getName() : "-";
            items.add(new SalesReportItem(
                s.getCreatedAt() != null ? s.getCreatedAt().format(DATETIME_FMT) : "-",
                s.getInvoiceNumber(),
                cust,
                doc,
                s.getPaymentMode(),
                s.getTotalTax(),
                s.getTotalProfit(),
                s.getTotalAmount()
            ));
        }
        return items;
    }

    /**
     * Counter Sale Report:
     * Retrieves strictly from dedicated 'counter_sales' table.
     */
    @Transactional(readOnly = true)
    public List<SalesReportItem> getCounterSalesReport(LocalDateTime from, LocalDateTime to) {
        accessControlService.assertAdmin();
        List<CounterSale> sales = counterSaleRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(from, to);
        List<SalesReportItem> items = new ArrayList<>();
        for (CounterSale cs : sales) {
            items.add(new SalesReportItem(
                cs.getCreatedAt() != null ? cs.getCreatedAt().format(DATETIME_FMT) : "-",
                cs.getReceiptNumber(),
                cs.getCustomerName() != null ? cs.getCustomerName() : "Walk-in Customer",
                "OTC Counter",
                cs.getPaymentMode(),
                cs.getTotalTax(),
                cs.getTotalProfit(),
                cs.getTotalAmount()
            ));
        }
        return items;
    }

    /**
     * Schedule H1 Sales Report
     */
    @Transactional(readOnly = true)
    public List<SalesReportItem> getScheduleH1SalesReport(LocalDateTime from, LocalDateTime to) {
        accessControlService.assertAdmin();
        List<Sale> sales = saleRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(from, to);
        List<SalesReportItem> items = new ArrayList<>();
        for (Sale s : sales) {
            boolean hasH1 = s.getItems().stream()
                .anyMatch(i -> i.getProduct() != null && i.getProduct().isScheduleH1());
            if (hasH1) {
                String cust = s.getCustomer() != null ? s.getCustomer().getName() : "Patient";
                String doc = s.getDoctor() != null ? s.getDoctor().getName() + " [" + s.getDoctor().getRegistrationNumber() + "]" : "Required";
                items.add(new SalesReportItem(
                    s.getCreatedAt() != null ? s.getCreatedAt().format(DATETIME_FMT) : "-",
                    s.getInvoiceNumber(),
                    cust,
                    doc,
                    s.getPaymentMode(),
                    s.getTotalTax(),
                    s.getTotalProfit(),
                    s.getTotalAmount()
                ));
            }
        }
        return items;
    }

    /**
     * Schedule H Sales Report (Prescription Required)
     */
    @Transactional(readOnly = true)
    public List<SalesReportItem> getScheduleHSalesReport(LocalDateTime from, LocalDateTime to) {
        accessControlService.assertAdmin();
        List<Sale> sales = saleRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(from, to);
        List<SalesReportItem> items = new ArrayList<>();
        for (Sale s : sales) {
            boolean hasH = s.getItems().stream()
                .anyMatch(i -> i.getProduct() != null && (i.getProduct().isPrescriptionRequired() || i.getProduct().isScheduleH1()));
            if (hasH) {
                String cust = s.getCustomer() != null ? s.getCustomer().getName() : "Patient";
                String doc = s.getDoctor() != null ? s.getDoctor().getName() : "Prescribed";
                items.add(new SalesReportItem(
                    s.getCreatedAt() != null ? s.getCreatedAt().format(DATETIME_FMT) : "-",
                    s.getInvoiceNumber(),
                    cust,
                    doc,
                    s.getPaymentMode(),
                    s.getTotalTax(),
                    s.getTotalProfit(),
                    s.getTotalAmount()
                ));
            }
        }
        return items;
    }

    // =========================================================================
    // B. PURCHASE REPORTS (ADMIN ONLY)
    // =========================================================================

    public static class PurchaseReportItem {
        public String date;
        public String invoiceNumber;
        public String supplierName;
        public String gstin;
        public BigDecimal taxableAmount;
        public BigDecimal taxAmount;
        public BigDecimal totalAmount;

        public PurchaseReportItem(String date, String invoiceNumber, String supplierName, String gstin,
                                  BigDecimal taxableAmount, BigDecimal taxAmount, BigDecimal totalAmount) {
            this.date = date;
            this.invoiceNumber = invoiceNumber;
            this.supplierName = supplierName;
            this.gstin = gstin;
            this.taxableAmount = taxableAmount;
            this.taxAmount = taxAmount;
            this.totalAmount = totalAmount;
        }

        public String getDate() { return date; }
        public String getInvoiceNumber() { return invoiceNumber; }
        public String getSupplierName() { return supplierName; }
        public String getGstin() { return gstin; }
        public BigDecimal getTaxableAmount() { return taxableAmount; }
        public BigDecimal getTaxAmount() { return taxAmount; }
        public BigDecimal getTotalAmount() { return totalAmount; }
    }

    @Transactional(readOnly = true)
    public List<PurchaseReportItem> getOverallPurchaseReport(LocalDateTime from, LocalDateTime to) {
        accessControlService.assertAdmin();
        List<Purchase> purchases = purchaseRepository.findByDateBetweenOrderByDateDesc(from, to);
        List<PurchaseReportItem> items = new ArrayList<>();
        for (Purchase p : purchases) {
            String supp = p.getVendor() != null ? p.getVendor().getCompanyName() : "Supplier";
            String gstin = p.getVendor() != null ? p.getVendor().getGstin() : "-";
            items.add(new PurchaseReportItem(
                p.getInvoiceDate() != null ? p.getInvoiceDate().format(DATE_FMT) : "-",
                p.getInvoiceNumber(),
                supp,
                gstin,
                p.getTaxableAmount(),
                p.getTotalTax(),
                p.getTotalAmount()
            ));
        }
        return items;
    }

    @Transactional(readOnly = true)
    public List<PurchaseReportItem> getSupplierWisePurchaseReport(LocalDateTime from, LocalDateTime to) {
        accessControlService.assertAdmin();
        List<Purchase> purchases = purchaseRepository.findByDateBetweenOrderByDateDesc(from, to);
        Map<String, PurchaseReportItem> grouped = new HashMap<>();

        for (Purchase p : purchases) {
            String supp = p.getVendor() != null ? p.getVendor().getCompanyName() : "Other Supplier";
            String gstin = p.getVendor() != null ? p.getVendor().getGstin() : "-";

            PurchaseReportItem existing = grouped.get(supp);
            if (existing == null) {
                grouped.put(supp, new PurchaseReportItem(
                    "All Invoices",
                    "Multiple",
                    supp,
                    gstin,
                    p.getTaxableAmount(),
                    p.getTotalTax(),
                    p.getTotalAmount()
                ));
            } else {
                existing.taxableAmount = existing.taxableAmount.add(p.getTaxableAmount());
                existing.taxAmount = existing.taxAmount.add(p.getTotalTax());
                existing.totalAmount = existing.totalAmount.add(p.getTotalAmount());
            }
        }
        return new ArrayList<>(grouped.values());
    }

    // =========================================================================
    // C. CUSTOMER REPORTS (ADMIN ONLY)
    // =========================================================================

    public static class CustomerReportItem {
        public String customerName;
        public String phone;
        public String gstin;
        public int invoiceCount;
        public BigDecimal totalSales;
        public BigDecimal outstandingBalance;

        public CustomerReportItem(String customerName, String phone, String gstin, int invoiceCount,
                                  BigDecimal totalSales, BigDecimal outstandingBalance) {
            this.customerName = customerName;
            this.phone = phone;
            this.gstin = gstin;
            this.invoiceCount = invoiceCount;
            this.totalSales = totalSales;
            this.outstandingBalance = outstandingBalance;
        }

        public String getCustomerName() { return customerName; }
        public String getPhone() { return phone; }
        public String getGstin() { return gstin; }
        public int getInvoiceCount() { return invoiceCount; }
        public BigDecimal getTotalSales() { return totalSales; }
        public BigDecimal getOutstandingBalance() { return outstandingBalance; }
    }

    @Transactional(readOnly = true)
    public List<CustomerReportItem> getCustomerSalesReport(LocalDateTime from, LocalDateTime to) {
        accessControlService.assertAdmin();
        List<Sale> sales = saleRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(from, to);
        Map<String, CustomerReportItem> grouped = new HashMap<>();

        for (Sale s : sales) {
            if (s.getCustomer() != null) {
                Customer c = s.getCustomer();
                CustomerReportItem item = grouped.computeIfAbsent(c.getId(), k -> new CustomerReportItem(
                    c.getName(),
                    c.getPhone() != null ? c.getPhone() : "-",
                    c.getGstin() != null ? c.getGstin() : "-",
                    0,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO
                ));
                item.invoiceCount++;
                item.totalSales = item.totalSales.add(s.getTotalAmount());
            }
        }
        return new ArrayList<>(grouped.values());
    }

    // =========================================================================
    // D. INVENTORY & AVAILABLE STOCK REPORTS (ADMIN ONLY)
    // Formula: Available Stock = Total Purchased Stock + Opening Stock + Other Stock In
    //                           - Regular Sales - Counter Sales - Other Stock Out
    // =========================================================================

    public static class InventoryStockReportItem {
        public String medicineName;
        public String dosageForm;
        public String batchNumber;
        public String expiryDate;
        public String rackLocation;
        public int totalPurchased;
        public int regularSalesQty;
        public int counterSalesQty;
        public int adjustmentsQty;
        public int availableStock;
        public BigDecimal mrp;
        public BigDecimal valuation;

        public InventoryStockReportItem(String medicineName, String dosageForm, String batchNumber,
                                        String expiryDate, String rackLocation, int totalPurchased,
                                        int regularSalesQty, int counterSalesQty, int adjustmentsQty,
                                        int availableStock, BigDecimal mrp, BigDecimal valuation) {
            this.medicineName = medicineName;
            this.dosageForm = dosageForm;
            this.batchNumber = batchNumber;
            this.expiryDate = expiryDate;
            this.rackLocation = rackLocation;
            this.totalPurchased = totalPurchased;
            this.regularSalesQty = regularSalesQty;
            this.counterSalesQty = counterSalesQty;
            this.adjustmentsQty = adjustmentsQty;
            this.availableStock = availableStock;
            this.mrp = mrp;
            this.valuation = valuation;
        }

        public String getMedicineName() { return medicineName; }
        public String getDosageForm() { return dosageForm; }
        public String getBatchNumber() { return batchNumber; }
        public String getExpiryDate() { return expiryDate; }
        public String getRackLocation() { return rackLocation; }
        public int getTotalPurchased() { return totalPurchased; }
        public int getRegularSalesQty() { return regularSalesQty; }
        public int getCounterSalesQty() { return counterSalesQty; }
        public int getAdjustmentsQty() { return adjustmentsQty; }
        public int getAvailableStock() { return availableStock; }
        public BigDecimal getMrp() { return mrp; }
        public BigDecimal getValuation() { return valuation; }
    }

    @Transactional(readOnly = true)
    public List<InventoryStockReportItem> getAvailableStockReport() {
        accessControlService.assertAdmin();
        List<Batch> batches = batchRepository.findAllWithProduct();
        List<InventoryStockReportItem> items = new ArrayList<>();

        // Aggregate Regular Sales per batch
        Map<String, Integer> regSalesMap = new HashMap<>();
        List<SaleItem> allSaleItems = saleItemRepository.findAll();
        for (SaleItem si : allSaleItems) {
            if (si.getBatch() != null) {
                regSalesMap.merge(si.getBatch().getId(), si.getQuantity(), Integer::sum);
            }
        }

        // Aggregate Counter Sales per batch
        Map<String, Integer> counterSalesMap = new HashMap<>();
        List<CounterSaleItem> allCsItems = counterSaleItemRepository.findAll();
        for (CounterSaleItem csi : allCsItems) {
            if (csi.getBatch() != null) {
                counterSalesMap.merge(csi.getBatch().getId(), csi.getQuantity(), Integer::sum);
            }
        }

        for (Batch b : batches) {
            Product p = b.getProduct();
            String name = p != null ? p.getName() : "Unknown";
            String form = p != null ? p.getForm() : "TABLET";
            String exp = b.getExpiryDate() != null ? b.getExpiryDate().format(DATE_FMT) : "-";

            int regQty = regSalesMap.getOrDefault(b.getId(), 0);
            int csQty = counterSalesMap.getOrDefault(b.getId(), 0);
            int current = b.getCurrentStock();
            int purchased = current + regQty + csQty;

            BigDecimal mrp = b.getMrp() != null ? b.getMrp() : BigDecimal.ZERO;
            BigDecimal val = mrp.multiply(BigDecimal.valueOf(current)).setScale(2, RoundingMode.HALF_UP);

            items.add(new InventoryStockReportItem(
                name, form, b.getBatchNumber(), exp,
                b.getLocationRack() != null ? b.getLocationRack() : "-",
                purchased,
                regQty,
                csQty,
                0,
                current,
                mrp,
                val
            ));
        }
        return items;
    }

    @Transactional(readOnly = true)
    public List<InventoryStockReportItem> getLowStockReport(int threshold) {
        accessControlService.assertAdmin();
        return getAvailableStockReport().stream()
            .filter(item -> item.getAvailableStock() <= threshold)
            .toList();
    }

    // =========================================================================
    // E. CONDITIONAL OPERATIONS REPORT (ADMIN ONLY)
    // =========================================================================

    public static class ConditionalOperationItem {
        public String timestamp;
        public String operationType;
        public String medicineBatch;
        public int quantity;
        public String reason;
        public String status;

        public ConditionalOperationItem(String timestamp, String operationType, String medicineBatch,
                                        int quantity, String reason, String status) {
            this.timestamp = timestamp;
            this.operationType = operationType;
            this.medicineBatch = medicineBatch;
            this.quantity = quantity;
            this.reason = reason;
            this.status = status;
        }

        public String getTimestamp() { return timestamp; }
        public String getOperationType() { return operationType; }
        public String getMedicineBatch() { return medicineBatch; }
        public int getQuantity() { return quantity; }
        public String getReason() { return reason; }
        public String getStatus() { return status; }
    }

    @Transactional(readOnly = true)
    public List<ConditionalOperationItem> getConditionalOperationsReport(LocalDateTime from, LocalDateTime to) {
        accessControlService.assertAdmin();
        List<ConditionalOperationItem> items = new ArrayList<>();

        // 1. Stock Adjustments
        List<StockAdjustment> adjustments = stockAdjustmentRepository.findAll();
        for (StockAdjustment adj : adjustments) {
            if (adj.getCreatedAt() != null && !adj.getCreatedAt().isBefore(from) && !adj.getCreatedAt().isAfter(to)) {
                String med = adj.getBatch() != null ?
                    ((adj.getBatch().getProduct() != null ? adj.getBatch().getProduct().getName() : "") + " [" + adj.getBatch().getBatchNumber() + "]") : "-";
                items.add(new ConditionalOperationItem(
                    adj.getCreatedAt().format(DATETIME_FMT),
                    "Stock " + adj.getType(),
                    med,
                    adj.getQuantity(),
                    adj.getReason() != null ? adj.getReason() : "-",
                    "EXECUTED"
                ));
            }
        }

        // 2. Sales Returns
        List<SalesReturn> returns = salesReturnRepository.findAll();
        for (SalesReturn sr : returns) {
            if (sr.getCreatedAt() != null && !sr.getCreatedAt().isBefore(from) && !sr.getCreatedAt().isAfter(to)) {
                items.add(new ConditionalOperationItem(
                    sr.getCreatedAt().format(DATETIME_FMT),
                    "Sales Return Note",
                    sr.getCreditNoteNumber() != null ? sr.getCreditNoteNumber() : "CN",
                    1,
                    sr.getReason() != null ? sr.getReason() : "Refund",
                    "REFUNDED"
                ));
            }
        }

        items.sort((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()));
        return items;
    }

    // =========================================================================
    // EXPORT TO EXCEL & PDF
    // =========================================================================

    public byte[] exportToExcel(String sheetName, List<String> headers, List<List<Object>> rows) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet(sheetName);

            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(font);
            headerStyle.setFillForegroundColor(IndexedColors.TEAL.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.size(); i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers.get(i));
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (List<Object> rowData : rows) {
                Row row = sheet.createRow(rowIdx++);
                for (int col = 0; col < rowData.size(); col++) {
                    Cell cell = row.createCell(col);
                    Object val = rowData.get(col);
                    if (val instanceof Number) {
                        cell.setCellValue(((Number) val).doubleValue());
                    } else {
                        cell.setCellValue(val != null ? val.toString() : "");
                    }
                }
            }

            for (int i = 0; i < headers.size(); i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        }
    }

    public byte[] exportToPdf(String title, List<String> headers, List<List<Object>> rows) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            try (PDPageContentStream stream = new PDPageContentStream(doc, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 14);
                stream.newLineAtOffset(50, 780);
                stream.showText("SRI'S PHARMA HUB - " + title.toUpperCase());
                stream.endText();

                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 9);
                stream.newLineAtOffset(50, 765);
                stream.showText("Generated: " + LocalDateTime.now().format(DATETIME_FMT) + " | Confidential - Admin View Only");
                stream.endText();

                float y = 730;
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 8);
                stream.newLineAtOffset(50, y);
                StringBuilder headerLine = new StringBuilder();
                for (String h : headers) {
                    headerLine.append(String.format("%-18s ", h));
                }
                stream.showText(headerLine.toString());
                stream.endText();

                y -= 15;
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 8);
                int count = 0;
                for (List<Object> r : rows) {
                    if (y < 50 || count > 45) break;
                    stream.beginText();
                    stream.newLineAtOffset(50, y);
                    StringBuilder rowLine = new StringBuilder();
                    for (Object cell : r) {
                        String s = cell != null ? cell.toString() : "-";
                        if (s.length() > 16) s = s.substring(0, 16);
                        rowLine.append(String.format("%-18s ", s));
                    }
                    stream.showText(rowLine.toString());
                    stream.endText();
                    y -= 14;
                    count++;
                }
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        }
    }
}
