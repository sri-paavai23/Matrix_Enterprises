package com.matrixai.controller;

import com.matrixai.reporting.ExcelExportService;
import com.matrixai.service.GstComplianceService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class GstReportsController {

    private static final Logger log = LoggerFactory.getLogger(GstReportsController.class);
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    @FXML private DatePicker dtFrom;
    @FXML private DatePicker dtTo;

    // GSTR-1 Controls
    @FXML private Label lblB2bSummary;
    @FXML private Label lblB2cSummary;
    @FXML private Label lblDocRange;

    @FXML private TableView<GstComplianceService.HsnSummaryRow> tblHsnSummary;
    @FXML private TableColumn<GstComplianceService.HsnSummaryRow, String> colHsnCode;
    @FXML private TableColumn<GstComplianceService.HsnSummaryRow, String> colHsnDesc;
    @FXML private TableColumn<GstComplianceService.HsnSummaryRow, BigDecimal> colHsnQty;
    @FXML private TableColumn<GstComplianceService.HsnSummaryRow, BigDecimal> colHsnTaxable;
    @FXML private TableColumn<GstComplianceService.HsnSummaryRow, BigDecimal> colHsnCgst;
    @FXML private TableColumn<GstComplianceService.HsnSummaryRow, BigDecimal> colHsnSgst;
    @FXML private TableColumn<GstComplianceService.HsnSummaryRow, BigDecimal> colHsnIgst;

    // GSTR-3B Controls
    @FXML private Label lbl3bOutTaxable;
    @FXML private Label lbl3bOutCgst;
    @FXML private Label lbl3bOutSgst;
    @FXML private Label lbl3bItcTaxable;
    @FXML private Label lbl3bItcCgst;
    @FXML private Label lbl3bItcSgst;
    @FXML private Label lbl3bNetCgst;
    @FXML private Label lbl3bNetSgst;
    @FXML private Label lbl3bTotalNetPayable;

    // Sales Tax Register Controls
    @FXML private TableView<GstComplianceService.SalesTaxRegisterRow> tblSalesRegister;
    @FXML private TableColumn<GstComplianceService.SalesTaxRegisterRow, String> colSalInv;
    @FXML private TableColumn<GstComplianceService.SalesTaxRegisterRow, String> colSalDate;
    @FXML private TableColumn<GstComplianceService.SalesTaxRegisterRow, String> colSalCustomer;
    @FXML private TableColumn<GstComplianceService.SalesTaxRegisterRow, String> colSalGstin;
    @FXML private TableColumn<GstComplianceService.SalesTaxRegisterRow, String> colSalPos;
    @FXML private TableColumn<GstComplianceService.SalesTaxRegisterRow, String> colSalType;
    @FXML private TableColumn<GstComplianceService.SalesTaxRegisterRow, BigDecimal> colSalTaxable;
    @FXML private TableColumn<GstComplianceService.SalesTaxRegisterRow, BigDecimal> colSalCgst;
    @FXML private TableColumn<GstComplianceService.SalesTaxRegisterRow, BigDecimal> colSalSgst;
    @FXML private TableColumn<GstComplianceService.SalesTaxRegisterRow, BigDecimal> colSalIgst;
    @FXML private TableColumn<GstComplianceService.SalesTaxRegisterRow, BigDecimal> colSalTotal;

    // Purchase Tax Register Controls
    @FXML private TableView<GstComplianceService.PurchaseTaxRegisterRow> tblPurchaseRegister;
    @FXML private TableColumn<GstComplianceService.PurchaseTaxRegisterRow, String> colPurBill;
    @FXML private TableColumn<GstComplianceService.PurchaseTaxRegisterRow, String> colPurDate;
    @FXML private TableColumn<GstComplianceService.PurchaseTaxRegisterRow, String> colPurVendor;
    @FXML private TableColumn<GstComplianceService.PurchaseTaxRegisterRow, String> colPurGstin;
    @FXML private TableColumn<GstComplianceService.PurchaseTaxRegisterRow, String> colPurPos;
    @FXML private TableColumn<GstComplianceService.PurchaseTaxRegisterRow, String> colPurType;
    @FXML private TableColumn<GstComplianceService.PurchaseTaxRegisterRow, BigDecimal> colPurTaxable;
    @FXML private TableColumn<GstComplianceService.PurchaseTaxRegisterRow, BigDecimal> colPurCgst;
    @FXML private TableColumn<GstComplianceService.PurchaseTaxRegisterRow, BigDecimal> colPurSgst;
    @FXML private TableColumn<GstComplianceService.PurchaseTaxRegisterRow, BigDecimal> colPurIgst;
    @FXML private TableColumn<GstComplianceService.PurchaseTaxRegisterRow, BigDecimal> colPurTotal;

    private final GstComplianceService gstComplianceService;
    private final ExcelExportService excelExportService;
    private final com.matrixai.security.UserSession userSession;

    private final ObservableList<GstComplianceService.HsnSummaryRow> hsnList = FXCollections.observableArrayList();
    private final ObservableList<GstComplianceService.SalesTaxRegisterRow> salesRegisterList = FXCollections.observableArrayList();
    private final ObservableList<GstComplianceService.PurchaseTaxRegisterRow> purchaseRegisterList = FXCollections.observableArrayList();

    public GstReportsController(GstComplianceService gstComplianceService) {
        this(gstComplianceService, null, null);
    }

    @Autowired
    public GstReportsController(GstComplianceService gstComplianceService,
                                @Autowired(required = false) ExcelExportService excelExportService,
                                @Autowired(required = false) com.matrixai.security.UserSession userSession) {
        this.gstComplianceService = gstComplianceService;
        this.excelExportService = excelExportService;
        this.userSession = userSession;
    }

    @FXML
    public void initialize() {
        if (userSession != null && userSession.isStaff()) {
            throw new SecurityException("ACCESS DENIED: Staff role is not authorized to view financial and tax compliance reports.");
        }
        if (dtFrom != null) dtFrom.setValue(LocalDate.now().withDayOfMonth(1));
        if (dtTo != null) dtTo.setValue(LocalDate.now());

        setupHsnTable();
        setupSalesRegisterTable();
        setupPurchaseRegisterTable();

        handleGenerateReports();
    }

    private <T> void setCurrencyCellFactory(TableColumn<T, BigDecimal> column) {
        if (column == null) return;
        column.setCellFactory(col -> new TableCell<T, BigDecimal>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(String.format("₹ %.2f", item));
                    setStyle("-fx-alignment: CENTER-RIGHT; -fx-padding: 0 8 0 0;");
                }
            }
        });
    }

    private <T> void setQuantityCellFactory(TableColumn<T, BigDecimal> column) {
        if (column == null) return;
        column.setCellFactory(col -> new TableCell<T, BigDecimal>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(String.format("%.2f", item));
                    setStyle("-fx-alignment: CENTER-RIGHT; -fx-padding: 0 8 0 0;");
                }
            }
        });
    }

    private void setupHsnTable() {
        if (tblHsnSummary == null) return;
        if (colHsnCode != null) colHsnCode.setCellValueFactory(new PropertyValueFactory<>("hsnCode"));
        if (colHsnDesc != null) colHsnDesc.setCellValueFactory(new PropertyValueFactory<>("description"));
        if (colHsnQty != null) {
            colHsnQty.setCellValueFactory(new PropertyValueFactory<>("totalQty"));
            setQuantityCellFactory(colHsnQty);
        }
        if (colHsnTaxable != null) {
            colHsnTaxable.setCellValueFactory(new PropertyValueFactory<>("taxableValue"));
            setCurrencyCellFactory(colHsnTaxable);
        }
        if (colHsnCgst != null) {
            colHsnCgst.setCellValueFactory(new PropertyValueFactory<>("cgst"));
            setCurrencyCellFactory(colHsnCgst);
        }
        if (colHsnSgst != null) {
            colHsnSgst.setCellValueFactory(new PropertyValueFactory<>("sgst"));
            setCurrencyCellFactory(colHsnSgst);
        }
        if (colHsnIgst != null) {
            colHsnIgst.setCellValueFactory(new PropertyValueFactory<>("igst"));
            setCurrencyCellFactory(colHsnIgst);
        }

        tblHsnSummary.setItems(hsnList);
    }

    private void setupSalesRegisterTable() {
        if (tblSalesRegister == null) return;
        if (colSalInv != null) colSalInv.setCellValueFactory(new PropertyValueFactory<>("invoiceNumber"));
        if (colSalDate != null) {
            colSalDate.setCellValueFactory(cellData -> {
                if (cellData == null || cellData.getValue() == null) {
                    return new SimpleStringProperty("-");
                }
                LocalDateTime d = cellData.getValue().invoiceDate;
                return new SimpleStringProperty(d != null ? d.format(DATE_TIME_FMT) : "-");
            });
        }
        if (colSalCustomer != null) colSalCustomer.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        if (colSalGstin != null) colSalGstin.setCellValueFactory(new PropertyValueFactory<>("customerGstin"));
        if (colSalPos != null) colSalPos.setCellValueFactory(new PropertyValueFactory<>("placeOfSupply"));
        if (colSalType != null) colSalType.setCellValueFactory(new PropertyValueFactory<>("supplyType"));
        if (colSalTaxable != null) {
            colSalTaxable.setCellValueFactory(new PropertyValueFactory<>("taxableValue"));
            setCurrencyCellFactory(colSalTaxable);
        }
        if (colSalCgst != null) {
            colSalCgst.setCellValueFactory(new PropertyValueFactory<>("cgstAmount"));
            setCurrencyCellFactory(colSalCgst);
        }
        if (colSalSgst != null) {
            colSalSgst.setCellValueFactory(new PropertyValueFactory<>("sgstAmount"));
            setCurrencyCellFactory(colSalSgst);
        }
        if (colSalIgst != null) {
            colSalIgst.setCellValueFactory(new PropertyValueFactory<>("igstAmount"));
            setCurrencyCellFactory(colSalIgst);
        }
        if (colSalTotal != null) {
            colSalTotal.setCellValueFactory(new PropertyValueFactory<>("invoiceTotal"));
            setCurrencyCellFactory(colSalTotal);
        }

        tblSalesRegister.setItems(salesRegisterList);
    }

    private void setupPurchaseRegisterTable() {
        if (tblPurchaseRegister == null) return;
        if (colPurBill != null) colPurBill.setCellValueFactory(new PropertyValueFactory<>("billNumber"));
        if (colPurDate != null) {
            colPurDate.setCellValueFactory(cellData -> {
                if (cellData == null || cellData.getValue() == null) {
                    return new SimpleStringProperty("-");
                }
                LocalDateTime d = cellData.getValue().billDate;
                return new SimpleStringProperty(d != null ? d.format(DATE_TIME_FMT) : "-");
            });
        }
        if (colPurVendor != null) colPurVendor.setCellValueFactory(new PropertyValueFactory<>("vendorName"));
        if (colPurGstin != null) colPurGstin.setCellValueFactory(new PropertyValueFactory<>("vendorGstin"));
        if (colPurPos != null) colPurPos.setCellValueFactory(new PropertyValueFactory<>("placeOfSupply"));
        if (colPurType != null) colPurType.setCellValueFactory(new PropertyValueFactory<>("supplyType"));
        if (colPurTaxable != null) {
            colPurTaxable.setCellValueFactory(new PropertyValueFactory<>("taxableValue"));
            setCurrencyCellFactory(colPurTaxable);
        }
        if (colPurCgst != null) {
            colPurCgst.setCellValueFactory(new PropertyValueFactory<>("inputCgst"));
            setCurrencyCellFactory(colPurCgst);
        }
        if (colPurSgst != null) {
            colPurSgst.setCellValueFactory(new PropertyValueFactory<>("inputSgst"));
            setCurrencyCellFactory(colPurSgst);
        }
        if (colPurIgst != null) {
            colPurIgst.setCellValueFactory(new PropertyValueFactory<>("inputIgst"));
            setCurrencyCellFactory(colPurIgst);
        }
        if (colPurTotal != null) {
            colPurTotal.setCellValueFactory(new PropertyValueFactory<>("billTotal"));
            setCurrencyCellFactory(colPurTotal);
        }

        tblPurchaseRegister.setItems(purchaseRegisterList);
    }

    @FXML
    public void handleGenerateReports() {
        LocalDate fromDate = dtFrom != null && dtFrom.getValue() != null ? dtFrom.getValue() : LocalDate.now().minusMonths(1);
        LocalDate toDate = dtTo != null && dtTo.getValue() != null ? dtTo.getValue() : LocalDate.now();

        if (fromDate.isAfter(toDate)) {
            showAlert("Invalid Date Range", "'From Date' cannot be after 'To Date'.");
            return;
        }

        LocalDateTime fromTime = fromDate.atStartOfDay();
        LocalDateTime toTime = toDate.atTime(23, 59, 59);

        try {
            // 1. Generate GSTR-1
            GstComplianceService.Gstr1Report gstr1 = gstComplianceService.generateGstr1(fromTime, toTime);
            if (lblB2bSummary != null) {
                lblB2bSummary.setText(String.format("%d Invoices | ₹ %.2f", gstr1.b2bCount, gstr1.b2bTaxable != null ? gstr1.b2bTaxable : BigDecimal.ZERO));
            }
            if (lblB2cSummary != null) {
                lblB2cSummary.setText(String.format("%d Invoices | ₹ %.2f", gstr1.b2cCount, gstr1.b2cTaxable != null ? gstr1.b2cTaxable : BigDecimal.ZERO));
            }
            if (lblDocRange != null) {
                lblDocRange.setText(String.format("Docs: %d (%s to %s)", gstr1.totalDocuments,
                        gstr1.fromInvoice != null ? gstr1.fromInvoice : "-",
                        gstr1.toInvoice != null ? gstr1.toInvoice : "-"));
            }
            if (gstr1.hsnSummaries != null) {
                hsnList.setAll(gstr1.hsnSummaries);
            } else {
                hsnList.clear();
            }

            // 2. Generate GSTR-3B
            GstComplianceService.Gstr3bReport gstr3b = gstComplianceService.generateGstr3b(fromTime, toTime);
            if (lbl3bOutTaxable != null) lbl3bOutTaxable.setText(String.format("₹ %.2f", gstr3b.outwardTaxable != null ? gstr3b.outwardTaxable : BigDecimal.ZERO));
            if (lbl3bOutCgst != null) lbl3bOutCgst.setText(String.format("₹ %.2f", gstr3b.outwardCgst != null ? gstr3b.outwardCgst : BigDecimal.ZERO));
            if (lbl3bOutSgst != null) lbl3bOutSgst.setText(String.format("₹ %.2f", gstr3b.outwardSgst != null ? gstr3b.outwardSgst : BigDecimal.ZERO));

            if (lbl3bItcTaxable != null) lbl3bItcTaxable.setText(String.format("₹ %.2f", gstr3b.itcTaxable != null ? gstr3b.itcTaxable : BigDecimal.ZERO));
            if (lbl3bItcCgst != null) lbl3bItcCgst.setText(String.format("₹ %.2f", gstr3b.itcCgst != null ? gstr3b.itcCgst : BigDecimal.ZERO));
            if (lbl3bItcSgst != null) lbl3bItcSgst.setText(String.format("₹ %.2f", gstr3b.itcSgst != null ? gstr3b.itcSgst : BigDecimal.ZERO));

            if (lbl3bNetCgst != null) lbl3bNetCgst.setText(String.format("₹ %.2f", gstr3b.netCgstPayable != null ? gstr3b.netCgstPayable : BigDecimal.ZERO));
            if (lbl3bNetSgst != null) lbl3bNetSgst.setText(String.format("₹ %.2f", gstr3b.netSgstPayable != null ? gstr3b.netSgstPayable : BigDecimal.ZERO));
            if (lbl3bTotalNetPayable != null) lbl3bTotalNetPayable.setText(String.format("₹ %.2f", gstr3b.totalNetPayable != null ? gstr3b.totalNetPayable : BigDecimal.ZERO));

            // 3. Sales Tax Register
            List<GstComplianceService.SalesTaxRegisterRow> salesRows = gstComplianceService.generateSalesTaxRegister(fromTime, toTime);
            salesRegisterList.setAll(salesRows != null ? salesRows : List.of());

            // 4. Purchase Tax Register
            List<GstComplianceService.PurchaseTaxRegisterRow> purRows = gstComplianceService.generatePurchaseTaxRegister(fromTime, toTime);
            purchaseRegisterList.setAll(purRows != null ? purRows : List.of());

            log.info("GST Reports successfully generated for period {} to {}", fromDate, toDate);
        } catch (Exception e) {
            log.error("Failed to generate GST reports for period {} to {}", fromDate, toDate, e);
            showAlert("Report Generation Error", "Failed to retrieve GST reports from database:\n" + e.getMessage());
        }
    }

    @FXML
    public void handleExportSalesRegister() {
        if (excelExportService == null) {
            showAlert("Export Error", "Excel export service not available.");
            return;
        }

        if (salesRegisterList.isEmpty()) {
            showAlert("No Data", "There are no sales records in the selected period to export.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Sales Tax Register to Excel");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Files (*.xlsx)", "*.xlsx"));
        chooser.setInitialFileName("Sales_Tax_Register_" + LocalDate.now() + ".xlsx");
        
        Window owner = (dtFrom != null && dtFrom.getScene() != null) ? dtFrom.getScene().getWindow() : null;
        File file = chooser.showSaveDialog(owner);

        if (file != null) {
            try {
                byte[] data = excelExportService.exportSalesTaxRegister(salesRegisterList);
                try (FileOutputStream fos = new FileOutputStream(file)) {
                    fos.write(data);
                }
                log.info("Sales tax register successfully exported to {}", file.getAbsolutePath());
                showAlert("Export Success", "Sales tax register exported successfully to:\n" + file.getAbsolutePath());
            } catch (Exception e) {
                log.error("Failed to export sales tax register to {}", file.getAbsolutePath(), e);
                showAlert("Export Failed", "Error writing Excel file: " + e.getMessage());
            }
        }
    }

    @FXML
    public void handleExportPurchaseRegister() {
        if (excelExportService == null) {
            showAlert("Export Error", "Excel export service not available.");
            return;
        }

        if (purchaseRegisterList.isEmpty()) {
            showAlert("No Data", "There are no purchase records in the selected period to export.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Purchase Tax Register to Excel");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Files (*.xlsx)", "*.xlsx"));
        chooser.setInitialFileName("Purchase_Tax_Register_" + LocalDate.now() + ".xlsx");

        Window owner = (dtFrom != null && dtFrom.getScene() != null) ? dtFrom.getScene().getWindow() : null;
        File file = chooser.showSaveDialog(owner);

        if (file != null) {
            try {
                byte[] data = excelExportService.exportPurchaseTaxRegister(purchaseRegisterList);
                try (FileOutputStream fos = new FileOutputStream(file)) {
                    fos.write(data);
                }
                log.info("Purchase tax register successfully exported to {}", file.getAbsolutePath());
                showAlert("Export Success", "Purchase tax register exported successfully to:\n" + file.getAbsolutePath());
            } catch (Exception e) {
                log.error("Failed to export purchase tax register to {}", file.getAbsolutePath(), e);
                showAlert("Export Failed", "Error writing Excel file: " + e.getMessage());
            }
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        if (dtFrom != null && dtFrom.getScene() != null && dtFrom.getScene().getWindow() != null) {
            alert.initOwner(dtFrom.getScene().getWindow());
        }
        alert.showAndWait();
    }
}
