package com.matrixai.controller;

import com.matrixai.security.AccessControlService;
import com.matrixai.security.UserSession;
import com.matrixai.service.ReportService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.print.PrinterJob;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class ReportsController {

    private static final Logger log = LoggerFactory.getLogger(ReportsController.class);

    @FXML private TabPane tabPaneReports;
    @FXML private Label lblSecurityPill;

    // A. Sales Tab
    @FXML private ComboBox<String> cmbSalesReportType;
    @FXML private DatePicker dtSalesFrom;
    @FXML private DatePicker dtSalesTo;
    @FXML private TextField txtSearchSales;
    @FXML private Label lblSalesCount;
    @FXML private Label lblSalesTax;
    @FXML private Label lblSalesProfit;
    @FXML private Label lblSalesTotal;

    @FXML private TableView<ReportService.SalesReportItem> tblSalesReports;
    @FXML private TableColumn<ReportService.SalesReportItem, String> colSalesDate;
    @FXML private TableColumn<ReportService.SalesReportItem, String> colSalesInv;
    @FXML private TableColumn<ReportService.SalesReportItem, String> colSalesCust;
    @FXML private TableColumn<ReportService.SalesReportItem, String> colSalesDoc;
    @FXML private TableColumn<ReportService.SalesReportItem, String> colSalesMode;
    @FXML private TableColumn<ReportService.SalesReportItem, BigDecimal> colSalesTax;
    @FXML private TableColumn<ReportService.SalesReportItem, BigDecimal> colSalesProfit;
    @FXML private TableColumn<ReportService.SalesReportItem, BigDecimal> colSalesAmount;

    // B. Purchase Tab
    @FXML private ComboBox<String> cmbPurchaseReportType;
    @FXML private DatePicker dtPurchaseFrom;
    @FXML private DatePicker dtPurchaseTo;
    @FXML private TextField txtSearchPurchase;
    @FXML private Label lblPurchaseCount;
    @FXML private Label lblPurchaseTaxable;
    @FXML private Label lblPurchaseTax;
    @FXML private Label lblPurchaseTotal;

    @FXML private TableView<ReportService.PurchaseReportItem> tblPurchaseReports;
    @FXML private TableColumn<ReportService.PurchaseReportItem, String> colPurDate;
    @FXML private TableColumn<ReportService.PurchaseReportItem, String> colPurInv;
    @FXML private TableColumn<ReportService.PurchaseReportItem, String> colPurSupp;
    @FXML private TableColumn<ReportService.PurchaseReportItem, String> colPurGstin;
    @FXML private TableColumn<ReportService.PurchaseReportItem, BigDecimal> colPurTaxable;
    @FXML private TableColumn<ReportService.PurchaseReportItem, BigDecimal> colPurTax;
    @FXML private TableColumn<ReportService.PurchaseReportItem, BigDecimal> colPurTotal;

    // C. Customer Tab
    @FXML private DatePicker dtCustFrom;
    @FXML private DatePicker dtCustTo;
    @FXML private TextField txtSearchCustomer;
    @FXML private TableView<ReportService.CustomerReportItem> tblCustomerReports;
    @FXML private TableColumn<ReportService.CustomerReportItem, String> colCustReportName;
    @FXML private TableColumn<ReportService.CustomerReportItem, String> colCustReportPhone;
    @FXML private TableColumn<ReportService.CustomerReportItem, String> colCustReportGstin;
    @FXML private TableColumn<ReportService.CustomerReportItem, Integer> colCustReportInvoices;
    @FXML private TableColumn<ReportService.CustomerReportItem, BigDecimal> colCustReportSales;
    @FXML private TableColumn<ReportService.CustomerReportItem, BigDecimal> colCustReportOutstanding;

    // D. Inventory Tab
    @FXML private ComboBox<String> cmbInventoryReportType;
    @FXML private TextField txtSearchInventoryReport;
    @FXML private TableView<ReportService.InventoryStockReportItem> tblInventoryReports;
    @FXML private TableColumn<ReportService.InventoryStockReportItem, String> colInvMed;
    @FXML private TableColumn<ReportService.InventoryStockReportItem, String> colInvForm;
    @FXML private TableColumn<ReportService.InventoryStockReportItem, String> colInvBatch;
    @FXML private TableColumn<ReportService.InventoryStockReportItem, String> colInvExp;
    @FXML private TableColumn<ReportService.InventoryStockReportItem, String> colInvRack;
    @FXML private TableColumn<ReportService.InventoryStockReportItem, Integer> colInvPurchased;
    @FXML private TableColumn<ReportService.InventoryStockReportItem, Integer> colInvRegSales;
    @FXML private TableColumn<ReportService.InventoryStockReportItem, Integer> colInvCounterSales;
    @FXML private TableColumn<ReportService.InventoryStockReportItem, Integer> colInvAvailable;
    @FXML private TableColumn<ReportService.InventoryStockReportItem, BigDecimal> colInvMrp;
    @FXML private TableColumn<ReportService.InventoryStockReportItem, BigDecimal> colInvValuation;

    // E. Operations Tab
    @FXML private DatePicker dtOpsFrom;
    @FXML private DatePicker dtOpsTo;
    @FXML private TextField txtSearchOps;
    @FXML private TableView<ReportService.ConditionalOperationItem> tblOpsReports;
    @FXML private TableColumn<ReportService.ConditionalOperationItem, String> colOpsTime;
    @FXML private TableColumn<ReportService.ConditionalOperationItem, String> colOpsType;
    @FXML private TableColumn<ReportService.ConditionalOperationItem, String> colOpsMed;
    @FXML private TableColumn<ReportService.ConditionalOperationItem, Integer> colOpsQty;
    @FXML private TableColumn<ReportService.ConditionalOperationItem, String> colOpsReason;
    @FXML private TableColumn<ReportService.ConditionalOperationItem, String> colOpsStatus;

    private final ReportService reportService;
    private final AccessControlService accessControlService;
    private final UserSession userSession;

    private final ObservableList<ReportService.SalesReportItem> salesData = FXCollections.observableArrayList();
    private final ObservableList<ReportService.PurchaseReportItem> purchaseData = FXCollections.observableArrayList();
    private final ObservableList<ReportService.CustomerReportItem> customerData = FXCollections.observableArrayList();
    private final ObservableList<ReportService.InventoryStockReportItem> inventoryData = FXCollections.observableArrayList();
    private final ObservableList<ReportService.ConditionalOperationItem> opsData = FXCollections.observableArrayList();

    public ReportsController(ReportService reportService,
                             AccessControlService accessControlService,
                             UserSession userSession) {
        this.reportService = reportService;
        this.accessControlService = accessControlService;
        this.userSession = userSession;
    }

    @FXML
    public void initialize() {
        // STRICT ADMIN ONLY GUARD
        accessControlService.assertAdmin();

        initDatePickers();
        initComboBoxes();
        setupSalesTable();
        setupPurchaseTable();
        setupCustomerTable();
        setupInventoryTable();
        setupOpsTable();

        handleGenerateSalesReports();
        handleGeneratePurchaseReports();
        handleGenerateCustomerReports();
        handleGenerateInventoryReports();
        handleGenerateOpsReports();
    }

    private void initDatePickers() {
        LocalDate startOfMonth = LocalDate.now().withDayOfMonth(1);
        LocalDate today = LocalDate.now();

        if (dtSalesFrom != null) dtSalesFrom.setValue(startOfMonth);
        if (dtSalesTo != null) dtSalesTo.setValue(today);
        if (dtPurchaseFrom != null) dtPurchaseFrom.setValue(startOfMonth);
        if (dtPurchaseTo != null) dtPurchaseTo.setValue(today);
        if (dtCustFrom != null) dtCustFrom.setValue(startOfMonth);
        if (dtCustTo != null) dtCustTo.setValue(today);
        if (dtOpsFrom != null) dtOpsFrom.setValue(startOfMonth);
        if (dtOpsTo != null) dtOpsTo.setValue(today);
    }

    private void initComboBoxes() {
        if (cmbSalesReportType != null) {
            cmbSalesReportType.getItems().addAll(
                "Overall Sales Report (Regular Only - Excl. Counter)",
                "Counter Sale Report (Dedicated counter_sales)",
                "Schedule H1 Compliance Sales Report",
                "Schedule H Prescription Sales Report"
            );
            cmbSalesReportType.getSelectionModel().select(0);
            cmbSalesReportType.setOnAction(e -> handleGenerateSalesReports());
        }

        if (cmbPurchaseReportType != null) {
            cmbPurchaseReportType.getItems().addAll(
                "Overall Inward Purchase Invoices",
                "Supplier-wise Inward Volume"
            );
            cmbPurchaseReportType.getSelectionModel().select(0);
            cmbPurchaseReportType.setOnAction(e -> handleGeneratePurchaseReports());
        }

        if (cmbInventoryReportType != null) {
            cmbInventoryReportType.getItems().addAll(
                "Available Stock Report (Live Deductions Formula)",
                "Low Stock Warning Report (<= 10 Units)"
            );
            cmbInventoryReportType.getSelectionModel().select(0);
            cmbInventoryReportType.setOnAction(e -> handleGenerateInventoryReports());
        }
    }

    private void setupSalesTable() {
        colSalesDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colSalesInv.setCellValueFactory(new PropertyValueFactory<>("invoiceNumber"));
        colSalesCust.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        colSalesDoc.setCellValueFactory(new PropertyValueFactory<>("doctorName"));
        colSalesMode.setCellValueFactory(new PropertyValueFactory<>("paymentMode"));
        colSalesTax.setCellValueFactory(new PropertyValueFactory<>("totalTax"));
        colSalesProfit.setCellValueFactory(new PropertyValueFactory<>("totalProfit"));
        colSalesAmount.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));
        tblSalesReports.setItems(salesData);

        if (txtSearchSales != null) {
            txtSearchSales.textProperty().addListener((obs, oldVal, newVal) -> filterSalesTable(newVal));
        }
    }

    private void setupPurchaseTable() {
        colPurDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colPurInv.setCellValueFactory(new PropertyValueFactory<>("invoiceNumber"));
        colPurSupp.setCellValueFactory(new PropertyValueFactory<>("supplierName"));
        colPurGstin.setCellValueFactory(new PropertyValueFactory<>("gstin"));
        colPurTaxable.setCellValueFactory(new PropertyValueFactory<>("taxableAmount"));
        colPurTax.setCellValueFactory(new PropertyValueFactory<>("taxAmount"));
        colPurTotal.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));
        tblPurchaseReports.setItems(purchaseData);

        if (txtSearchPurchase != null) {
            txtSearchPurchase.textProperty().addListener((obs, oldVal, newVal) -> filterPurchaseTable(newVal));
        }
    }

    private void setupCustomerTable() {
        colCustReportName.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        colCustReportPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colCustReportGstin.setCellValueFactory(new PropertyValueFactory<>("gstin"));
        colCustReportInvoices.setCellValueFactory(new PropertyValueFactory<>("invoiceCount"));
        colCustReportSales.setCellValueFactory(new PropertyValueFactory<>("totalSales"));
        colCustReportOutstanding.setCellValueFactory(new PropertyValueFactory<>("outstandingBalance"));
        tblCustomerReports.setItems(customerData);

        if (txtSearchCustomer != null) {
            txtSearchCustomer.textProperty().addListener((obs, oldVal, newVal) -> filterCustomerTable(newVal));
        }
    }

    private void setupInventoryTable() {
        colInvMed.setCellValueFactory(new PropertyValueFactory<>("medicineName"));
        colInvForm.setCellValueFactory(new PropertyValueFactory<>("dosageForm"));
        colInvBatch.setCellValueFactory(new PropertyValueFactory<>("batchNumber"));
        colInvExp.setCellValueFactory(new PropertyValueFactory<>("expiryDate"));
        colInvRack.setCellValueFactory(new PropertyValueFactory<>("rackLocation"));
        colInvPurchased.setCellValueFactory(new PropertyValueFactory<>("totalPurchased"));
        colInvRegSales.setCellValueFactory(new PropertyValueFactory<>("regularSalesQty"));
        colInvCounterSales.setCellValueFactory(new PropertyValueFactory<>("counterSalesQty"));
        colInvAvailable.setCellValueFactory(new PropertyValueFactory<>("availableStock"));
        colInvMrp.setCellValueFactory(new PropertyValueFactory<>("mrp"));
        colInvValuation.setCellValueFactory(new PropertyValueFactory<>("valuation"));
        tblInventoryReports.setItems(inventoryData);

        if (txtSearchInventoryReport != null) {
            txtSearchInventoryReport.textProperty().addListener((obs, oldVal, newVal) -> filterInventoryTable(newVal));
        }
    }

    private void setupOpsTable() {
        colOpsTime.setCellValueFactory(new PropertyValueFactory<>("timestamp"));
        colOpsType.setCellValueFactory(new PropertyValueFactory<>("operationType"));
        colOpsMed.setCellValueFactory(new PropertyValueFactory<>("medicineBatch"));
        colOpsQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colOpsReason.setCellValueFactory(new PropertyValueFactory<>("reason"));
        colOpsStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        tblOpsReports.setItems(opsData);

        if (txtSearchOps != null) {
            txtSearchOps.textProperty().addListener((obs, oldVal, newVal) -> filterOpsTable(newVal));
        }
    }

    // =========================================================================
    // GENERATION HANDLERS
    // =========================================================================

    @FXML
    public void handleGenerateSalesReports() {
        accessControlService.assertAdmin();
        LocalDateTime from = (dtSalesFrom.getValue() != null ? dtSalesFrom.getValue() : LocalDate.now().minusMonths(1)).atStartOfDay();
        LocalDateTime to = (dtSalesTo.getValue() != null ? dtSalesTo.getValue() : LocalDate.now()).atTime(23, 59, 59);

        String type = cmbSalesReportType.getValue() != null ? cmbSalesReportType.getValue() : "";
        List<ReportService.SalesReportItem> list;

        if (type.contains("Counter")) {
            list = reportService.getCounterSalesReport(from, to);
        } else if (type.contains("H1")) {
            list = reportService.getScheduleH1SalesReport(from, to);
        } else if (type.contains("Schedule H")) {
            list = reportService.getScheduleHSalesReport(from, to);
        } else {
            list = reportService.getOverallSalesReport(from, to);
        }

        salesData.setAll(list);
        updateSalesMetrics(list);
    }

    private void updateSalesMetrics(List<ReportService.SalesReportItem> list) {
        BigDecimal totalTax = BigDecimal.ZERO;
        BigDecimal totalProfit = BigDecimal.ZERO;
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (ReportService.SalesReportItem item : list) {
            totalTax = totalTax.add(item.getTotalTax());
            totalProfit = totalProfit.add(item.getTotalProfit());
            totalAmount = totalAmount.add(item.getTotalAmount());
        }

        lblSalesCount.setText("Records: " + list.size());
        lblSalesTax.setText(String.format("Total GST: ₹ %.2f", totalTax));
        lblSalesProfit.setText(String.format("Total Gross Profit: ₹ %.2f", totalProfit));
        lblSalesTotal.setText(String.format("Net Sales Revenue: ₹ %.2f", totalAmount));
    }

    private void filterSalesTable(String query) {
        if (query == null || query.trim().isEmpty()) {
            handleGenerateSalesReports();
            return;
        }
        String q = query.trim().toLowerCase();
        tblSalesReports.setItems(salesData.filtered(i ->
            (i.getInvoiceNumber() != null && i.getInvoiceNumber().toLowerCase().contains(q)) ||
            (i.getCustomerName() != null && i.getCustomerName().toLowerCase().contains(q)) ||
            (i.getDoctorName() != null && i.getDoctorName().toLowerCase().contains(q))
        ));
    }

    @FXML
    public void handleGeneratePurchaseReports() {
        accessControlService.assertAdmin();
        LocalDateTime from = (dtPurchaseFrom.getValue() != null ? dtPurchaseFrom.getValue() : LocalDate.now().minusMonths(1)).atStartOfDay();
        LocalDateTime to = (dtPurchaseTo.getValue() != null ? dtPurchaseTo.getValue() : LocalDate.now()).atTime(23, 59, 59);

        String type = cmbPurchaseReportType.getValue() != null ? cmbPurchaseReportType.getValue() : "";
        List<ReportService.PurchaseReportItem> list;

        if (type.contains("Supplier-wise")) {
            list = reportService.getSupplierWisePurchaseReport(from, to);
        } else {
            list = reportService.getOverallPurchaseReport(from, to);
        }

        purchaseData.setAll(list);
        updatePurchaseMetrics(list);
    }

    private void updatePurchaseMetrics(List<ReportService.PurchaseReportItem> list) {
        BigDecimal totalTaxable = BigDecimal.ZERO;
        BigDecimal totalTax = BigDecimal.ZERO;
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (ReportService.PurchaseReportItem item : list) {
            totalTaxable = totalTaxable.add(item.getTaxableAmount());
            totalTax = totalTax.add(item.getTaxAmount());
            totalAmount = totalAmount.add(item.getTotalAmount());
        }

        lblPurchaseCount.setText("Inward Invoices: " + list.size());
        lblPurchaseTaxable.setText(String.format("Taxable Value: ₹ %.2f", totalTaxable));
        lblPurchaseTax.setText(String.format("Input Tax (ITC): ₹ %.2f", totalTax));
        lblPurchaseTotal.setText(String.format("Total Purchases: ₹ %.2f", totalAmount));
    }

    private void filterPurchaseTable(String query) {
        if (query == null || query.trim().isEmpty()) {
            handleGeneratePurchaseReports();
            return;
        }
        String q = query.trim().toLowerCase();
        tblPurchaseReports.setItems(purchaseData.filtered(i ->
            (i.getInvoiceNumber() != null && i.getInvoiceNumber().toLowerCase().contains(q)) ||
            (i.getSupplierName() != null && i.getSupplierName().toLowerCase().contains(q))
        ));
    }

    @FXML
    public void handleGenerateCustomerReports() {
        accessControlService.assertAdmin();
        LocalDateTime from = (dtCustFrom.getValue() != null ? dtCustFrom.getValue() : LocalDate.now().minusMonths(1)).atStartOfDay();
        LocalDateTime to = (dtCustTo.getValue() != null ? dtCustTo.getValue() : LocalDate.now()).atTime(23, 59, 59);

        List<ReportService.CustomerReportItem> list = reportService.getCustomerSalesReport(from, to);
        customerData.setAll(list);
    }

    private void filterCustomerTable(String query) {
        if (query == null || query.trim().isEmpty()) {
            handleGenerateCustomerReports();
            return;
        }
        String q = query.trim().toLowerCase();
        tblCustomerReports.setItems(customerData.filtered(i ->
            (i.getCustomerName() != null && i.getCustomerName().toLowerCase().contains(q)) ||
            (i.getPhone() != null && i.getPhone().contains(q))
        ));
    }

    @FXML
    public void handleGenerateInventoryReports() {
        accessControlService.assertAdmin();
        String type = cmbInventoryReportType.getValue() != null ? cmbInventoryReportType.getValue() : "";
        List<ReportService.InventoryStockReportItem> list;

        if (type.contains("Low Stock")) {
            list = reportService.getLowStockReport(10);
        } else {
            list = reportService.getAvailableStockReport();
        }

        inventoryData.setAll(list);
    }

    private void filterInventoryTable(String query) {
        if (query == null || query.trim().isEmpty()) {
            handleGenerateInventoryReports();
            return;
        }
        String q = query.trim().toLowerCase();
        tblInventoryReports.setItems(inventoryData.filtered(i ->
            (i.getMedicineName() != null && i.getMedicineName().toLowerCase().contains(q)) ||
            (i.getBatchNumber() != null && i.getBatchNumber().toLowerCase().contains(q)) ||
            (i.getRackLocation() != null && i.getRackLocation().toLowerCase().contains(q))
        ));
    }

    @FXML
    public void handleGenerateOpsReports() {
        accessControlService.assertAdmin();
        LocalDateTime from = (dtOpsFrom.getValue() != null ? dtOpsFrom.getValue() : LocalDate.now().minusMonths(1)).atStartOfDay();
        LocalDateTime to = (dtOpsTo.getValue() != null ? dtOpsTo.getValue() : LocalDate.now()).atTime(23, 59, 59);

        List<ReportService.ConditionalOperationItem> list = reportService.getConditionalOperationsReport(from, to);
        opsData.setAll(list);
    }

    private void filterOpsTable(String query) {
        if (query == null || query.trim().isEmpty()) {
            handleGenerateOpsReports();
            return;
        }
        String q = query.trim().toLowerCase();
        tblOpsReports.setItems(opsData.filtered(i ->
            (i.getMedicineBatch() != null && i.getMedicineBatch().toLowerCase().contains(q)) ||
            (i.getReason() != null && i.getReason().toLowerCase().contains(q))
        ));
    }

    // =========================================================================
    // PRINT & EXPORT HANDLERS
    // =========================================================================

    @FXML
    public void handlePrintSales() {
        printTableView(tblSalesReports, "Sales Report");
    }

    @FXML
    public void handlePrintPurchases() {
        printTableView(tblPurchaseReports, "Purchase Report");
    }

    private void printTableView(TableView<?> table, String jobName) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job != null && job.showPrintDialog(table.getScene().getWindow())) {
            boolean success = job.printPage(table);
            if (success) {
                job.endJob();
                showAlert("Print Job Dispatched", jobName + " has been sent to the printer.");
            }
        }
    }

    @FXML
    public void handleExportSalesExcel() {
        List<String> headers = List.of("Date", "Document No", "Customer", "Doctor/Channel", "Mode", "Tax (Rs)", "Profit (Rs)", "Amount (Rs)");
        List<List<Object>> rows = new ArrayList<>();
        for (ReportService.SalesReportItem i : tblSalesReports.getItems()) {
            rows.add(List.of(i.getDate(), i.getInvoiceNumber(), i.getCustomerName(), i.getDoctorName(), i.getPaymentMode(), i.getTotalTax(), i.getTotalProfit(), i.getTotalAmount()));
        }
        exportExcelFile("Sales_Report", headers, rows);
    }

    @FXML
    public void handleExportSalesPdf() {
        List<String> headers = List.of("Date", "Doc No", "Customer", "Doctor", "Mode", "Tax", "Profit", "Amount");
        List<List<Object>> rows = new ArrayList<>();
        for (ReportService.SalesReportItem i : tblSalesReports.getItems()) {
            rows.add(List.of(i.getDate(), i.getInvoiceNumber(), i.getCustomerName(), i.getDoctorName(), i.getPaymentMode(), i.getTotalTax(), i.getTotalProfit(), i.getTotalAmount()));
        }
        exportPdfFile("Sales_Report", headers, rows);
    }

    @FXML
    public void handleExportPurchaseExcel() {
        List<String> headers = List.of("Date", "Invoice No", "Supplier", "GSTIN", "Taxable (Rs)", "Tax (Rs)", "Total Inward (Rs)");
        List<List<Object>> rows = new ArrayList<>();
        for (ReportService.PurchaseReportItem i : tblPurchaseReports.getItems()) {
            rows.add(List.of(i.getDate(), i.getInvoiceNumber(), i.getSupplierName(), i.getGstin(), i.getTaxableAmount(), i.getTaxAmount(), i.getTotalAmount()));
        }
        exportExcelFile("Purchase_Report", headers, rows);
    }

    @FXML
    public void handleExportPurchasePdf() {
        List<String> headers = List.of("Date", "Inv No", "Supplier", "GSTIN", "Taxable", "Tax", "Total");
        List<List<Object>> rows = new ArrayList<>();
        for (ReportService.PurchaseReportItem i : tblPurchaseReports.getItems()) {
            rows.add(List.of(i.getDate(), i.getInvoiceNumber(), i.getSupplierName(), i.getGstin(), i.getTaxableAmount(), i.getTaxAmount(), i.getTotalAmount()));
        }
        exportPdfFile("Purchase_Report", headers, rows);
    }

    @FXML
    public void handleExportCustomerExcel() {
        List<String> headers = List.of("Customer Name", "Phone", "GSTIN", "Invoices", "Total Sales (Rs)", "Outstanding (Rs)");
        List<List<Object>> rows = new ArrayList<>();
        for (ReportService.CustomerReportItem i : tblCustomerReports.getItems()) {
            rows.add(List.of(i.getCustomerName(), i.getPhone(), i.getGstin(), i.getInvoiceCount(), i.getTotalSales(), i.getOutstandingBalance()));
        }
        exportExcelFile("Customer_Sales_Report", headers, rows);
    }

    @FXML
    public void handleExportCustomerPdf() {
        List<String> headers = List.of("Customer", "Phone", "GSTIN", "Invoices", "Sales Vol", "Outstanding");
        List<List<Object>> rows = new ArrayList<>();
        for (ReportService.CustomerReportItem i : tblCustomerReports.getItems()) {
            rows.add(List.of(i.getCustomerName(), i.getPhone(), i.getGstin(), i.getInvoiceCount(), i.getTotalSales(), i.getOutstandingBalance()));
        }
        exportPdfFile("Customer_Report", headers, rows);
    }

    @FXML
    public void handleExportInventoryExcel() {
        List<String> headers = List.of("Medicine Name", "Form", "Batch", "Expiry", "Rack", "Purchased", "Reg Sales", "Counter Sales", "Available", "MRP", "Valuation (Rs)");
        List<List<Object>> rows = new ArrayList<>();
        for (ReportService.InventoryStockReportItem i : tblInventoryReports.getItems()) {
            rows.add(List.of(i.getMedicineName(), i.getDosageForm(), i.getBatchNumber(), i.getExpiryDate(), i.getRackLocation(), i.getTotalPurchased(), i.getRegularSalesQty(), i.getCounterSalesQty(), i.getAvailableStock(), i.getMrp(), i.getValuation()));
        }
        exportExcelFile("Available_Stock_Report", headers, rows);
    }

    @FXML
    public void handleExportInventoryPdf() {
        List<String> headers = List.of("Medicine", "Form", "Batch", "Expiry", "Rack", "Purch", "Reg", "Counter", "Avail", "MRP", "Valuation");
        List<List<Object>> rows = new ArrayList<>();
        for (ReportService.InventoryStockReportItem i : tblInventoryReports.getItems()) {
            rows.add(List.of(i.getMedicineName(), i.getDosageForm(), i.getBatchNumber(), i.getExpiryDate(), i.getRackLocation(), i.getTotalPurchased(), i.getRegularSalesQty(), i.getCounterSalesQty(), i.getAvailableStock(), i.getMrp(), i.getValuation()));
        }
        exportPdfFile("Stock_Report", headers, rows);
    }

    @FXML
    public void handleExportOpsExcel() {
        List<String> headers = List.of("Timestamp", "Operation Type", "Medicine / Doc", "Qty", "Reason", "Status");
        List<List<Object>> rows = new ArrayList<>();
        for (ReportService.ConditionalOperationItem i : tblOpsReports.getItems()) {
            rows.add(List.of(i.getTimestamp(), i.getOperationType(), i.getMedicineBatch(), i.getQuantity(), i.getReason(), i.getStatus()));
        }
        exportExcelFile("Operations_Audit_Report", headers, rows);
    }

    @FXML
    public void handleExportOpsPdf() {
        List<String> headers = List.of("Time", "Operation", "Target", "Qty", "Reason", "Status");
        List<List<Object>> rows = new ArrayList<>();
        for (ReportService.ConditionalOperationItem i : tblOpsReports.getItems()) {
            rows.add(List.of(i.getTimestamp(), i.getOperationType(), i.getMedicineBatch(), i.getQuantity(), i.getReason(), i.getStatus()));
        }
        exportPdfFile("Operations_Audit", headers, rows);
    }

    private void exportExcelFile(String defaultFileName, List<String> headers, List<List<Object>> rows) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Export to Excel (.xlsx)");
        fc.setInitialFileName(defaultFileName + "_" + System.currentTimeMillis() + ".xlsx");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Files (*.xlsx)", "*.xlsx"));
        File file = fc.showSaveDialog(tabPaneReports.getScene().getWindow());
        if (file != null) {
            try (FileOutputStream fos = new FileOutputStream(file)) {
                byte[] data = reportService.exportToExcel(defaultFileName, headers, rows);
                fos.write(data);
                showAlert("Export Complete", "Exported successfully to: " + file.getAbsolutePath());
            } catch (Exception e) {
                showAlert("Export Error", "Failed to export Excel file: " + e.getMessage());
            }
        }
    }

    private void exportPdfFile(String defaultFileName, List<String> headers, List<List<Object>> rows) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Export to PDF (.pdf)");
        fc.setInitialFileName(defaultFileName + "_" + System.currentTimeMillis() + ".pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files (*.pdf)", "*.pdf"));
        File file = fc.showSaveDialog(tabPaneReports.getScene().getWindow());
        if (file != null) {
            try (FileOutputStream fos = new FileOutputStream(file)) {
                byte[] data = reportService.exportToPdf(defaultFileName, headers, rows);
                fos.write(data);
                showAlert("Export Complete", "Exported successfully to: " + file.getAbsolutePath());
            } catch (Exception e) {
                showAlert("Export Error", "Failed to export PDF file: " + e.getMessage());
            }
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
