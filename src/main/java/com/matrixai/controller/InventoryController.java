package com.matrixai.controller;

import com.matrixai.entity.Product;
import com.matrixai.reporting.ExcelExportService;
import com.matrixai.repository.ProductRepository;
import com.matrixai.security.UserSession;
import com.matrixai.service.FifoInventoryService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Component
public class InventoryController {

    private static final Logger log = LoggerFactory.getLogger(InventoryController.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private TextField txtSearchInventory;
    @FXML private ComboBox<String> cmbFilterStatus;
    @FXML private Label lblTotalValuation;

    @FXML private TableView<FifoInventoryService.StockValuationItem> tblInventory;
    @FXML private TableColumn<FifoInventoryService.StockValuationItem, String> colMedicine;
    @FXML private TableColumn<FifoInventoryService.StockValuationItem, String> colDosage;
    @FXML private TableColumn<FifoInventoryService.StockValuationItem, String> colBatch;
    @FXML private TableColumn<FifoInventoryService.StockValuationItem, String> colExpiry;
    @FXML private TableColumn<FifoInventoryService.StockValuationItem, String> colRack;
    @FXML private TableColumn<FifoInventoryService.StockValuationItem, Integer> colStock;
    @FXML private TableColumn<FifoInventoryService.StockValuationItem, BigDecimal> colBuyRate;
    @FXML private TableColumn<FifoInventoryService.StockValuationItem, BigDecimal> colMrp;
    @FXML private TableColumn<FifoInventoryService.StockValuationItem, BigDecimal> colValuation;

    private final FifoInventoryService fifoInventoryService;
    private final ProductRepository productRepository;
    private final ExcelExportService excelExportService;
    private final UserSession userSession;

    private final ObservableList<FifoInventoryService.StockValuationItem> masterList = FXCollections.observableArrayList();
    private final ObservableList<FifoInventoryService.StockValuationItem> filteredList = FXCollections.observableArrayList();

    public InventoryController(FifoInventoryService fifoInventoryService,
                               ProductRepository productRepository,
                               ExcelExportService excelExportService,
                               UserSession userSession) {
        this.fifoInventoryService = fifoInventoryService;
        this.productRepository = productRepository;
        this.excelExportService = excelExportService;
        this.userSession = userSession;
    }

    @FXML
    public void initialize() {
        setupTable();
        setupFilters();
        loadInventoryData();
    }

    private void setupTable() {
        colMedicine.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colDosage.setCellValueFactory(new PropertyValueFactory<>("dosageForm"));
        colBatch.setCellValueFactory(new PropertyValueFactory<>("batchNumber"));
        colExpiry.setCellValueFactory(cellData -> {
            LocalDate exp = cellData.getValue().expiryDate;
            return new javafx.beans.property.SimpleStringProperty(exp != null ? exp.format(DATE_FMT) : "-");
        });
        colRack.setCellValueFactory(new PropertyValueFactory<>("rackLocation"));
        colStock.setCellValueFactory(new PropertyValueFactory<>("currentStock"));
        colBuyRate.setCellValueFactory(new PropertyValueFactory<>("purchasePrice"));
        colMrp.setCellValueFactory(new PropertyValueFactory<>("mrp"));
        colValuation.setCellValueFactory(new PropertyValueFactory<>("totalPurchaseValue"));

        // Restrict purchase cost and inventory valuation columns for Staff
        boolean canViewCosts = userSession != null && userSession.canViewPurchaseCost();
        if (colBuyRate != null) {
            colBuyRate.setVisible(canViewCosts);
        }
        if (colValuation != null) {
            colValuation.setVisible(canViewCosts);
        }

        // Highlight expired or near-expiry rows
        colExpiry.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || "-".equals(item)) {
                    setText(item);
                    setStyle("");
                } else {
                    setText(item);
                    FifoInventoryService.StockValuationItem row = getTableView().getItems().get(getIndex());
                    if (row.expiryDate != null) {
                        if (row.expiryDate.isBefore(LocalDate.now())) {
                            setStyle("-fx-text-fill: #EF4444; -fx-font-weight: bold;");
                        } else if (row.expiryDate.isBefore(LocalDate.now().plusDays(90))) {
                            setStyle("-fx-text-fill: #F59E0B; -fx-font-weight: bold;");
                        } else {
                            setStyle("");
                        }
                    }
                }
            }
        });

        tblInventory.setItems(filteredList);
    }

    private void setupFilters() {
        cmbFilterStatus.getItems().addAll("All Stock", "Low Stock (<= 10)", "Near Expiry (<= 90d)", "Expired Stock");
        cmbFilterStatus.getSelectionModel().select(0);

        cmbFilterStatus.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> applyFilters());
        txtSearchInventory.textProperty().addListener((obs, o, n) -> applyFilters());
    }

    private void loadInventoryData() {
        List<FifoInventoryService.StockValuationItem> items = fifoInventoryService.getStockValuationSummary();
        masterList.setAll(items);
        applyFilters();
    }

    private void applyFilters() {
        String query = txtSearchInventory.getText() != null ? txtSearchInventory.getText().trim().toLowerCase() : "";
        String statusFilter = cmbFilterStatus.getSelectionModel().getSelectedItem();
        LocalDate today = LocalDate.now();
        LocalDate ninetyDays = today.plusDays(90);

        List<FifoInventoryService.StockValuationItem> result = masterList.stream()
            .filter(item -> {
                if (query.isEmpty()) return true;
                return (item.productName != null && item.productName.toLowerCase().contains(query)) ||
                       (item.batchNumber != null && item.batchNumber.toLowerCase().contains(query)) ||
                       (item.rackLocation != null && item.rackLocation.toLowerCase().contains(query)) ||
                       (item.category != null && item.category.toLowerCase().contains(query));
            })
            .filter(item -> {
                if ("Low Stock (<= 10)".equals(statusFilter)) {
                    return item.currentStock <= 10;
                } else if ("Near Expiry (<= 90d)".equals(statusFilter)) {
                    return item.expiryDate != null && !item.expiryDate.isBefore(today) && !item.expiryDate.isAfter(ninetyDays);
                } else if ("Expired Stock".equals(statusFilter)) {
                    return item.expiryDate != null && item.expiryDate.isBefore(today);
                }
                return true;
            })
            .toList();

        filteredList.setAll(result);

        BigDecimal totalVal = result.stream()
            .map(it -> it.totalPurchaseValue)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (lblTotalValuation != null) {
            if (userSession != null && userSession.canViewPurchaseCost()) {
                lblTotalValuation.setText(String.format("Total Valuation: ₹ %.2f (%d batches)", totalVal, result.size()));
            } else {
                lblTotalValuation.setText(String.format("Stock Summary: %d active batches", result.size()));
            }
        }
    }

    @FXML
    public void handleOpenAddProduct() {
        Dialog<Product> dialog = new Dialog<>();
        dialog.setTitle("Add New Product Master");
        dialog.setHeaderText("Create Medicine Master with HSN & GST Rate");

        ButtonType btnSaveType = new ButtonType("Save Product", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSaveType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField txtName = new TextField();
        txtName.setPromptText("Paracetamol 650mg / Dolo 650");
        TextField txtGeneric = new TextField();
        txtGeneric.setPromptText("Paracetamol");
        ComboBox<String> cmbDosage = new ComboBox<>(FXCollections.observableArrayList("TABLET", "SYRUP", "CAPSULE", "INJECTION", "OINTMENT", "DROPS"));
        cmbDosage.getSelectionModel().select(0);
        TextField txtManufacturer = new TextField();
        txtManufacturer.setPromptText("Micro Labs Ltd");
        TextField txtHsn = new TextField("3004");
        ComboBox<BigDecimal> cmbGst = new ComboBox<>(FXCollections.observableArrayList(
            BigDecimal.valueOf(0), BigDecimal.valueOf(5), BigDecimal.valueOf(12), BigDecimal.valueOf(18), BigDecimal.valueOf(28)
        ));
        cmbGst.getSelectionModel().select(BigDecimal.valueOf(12));
        CheckBox chkScheduleH1 = new CheckBox("Schedule H1 Classification (Mandatory Doctor Prescriber)");

        grid.add(new Label("Medicine Name:"), 0, 0);
        grid.add(txtName, 1, 0);
        grid.add(new Label("Generic / Salt:"), 0, 1);
        grid.add(txtGeneric, 1, 1);
        grid.add(new Label("Dosage Form:"), 0, 2);
        grid.add(cmbDosage, 1, 2);
        grid.add(new Label("Manufacturer:"), 0, 3);
        grid.add(txtManufacturer, 1, 3);
        grid.add(new Label("HSN Code:"), 0, 4);
        grid.add(txtHsn, 1, 4);
        grid.add(new Label("Applicable GST %:"), 0, 5);
        grid.add(cmbGst, 1, 5);
        grid.add(chkScheduleH1, 1, 6);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == btnSaveType) {
                if (txtName.getText() == null || txtName.getText().trim().isEmpty()) {
                    return null;
                }
                Product p = new Product();
                p.setId("prod_" + System.currentTimeMillis());
                p.setName(txtName.getText().trim());
                p.setGenericName(txtGeneric.getText() != null ? txtGeneric.getText().trim() : null);
                p.setDosageForm(cmbDosage.getValue());
                p.setManufacturer(txtManufacturer.getText() != null ? txtManufacturer.getText().trim() : null);
                p.setHsnCode(txtHsn.getText() != null ? txtHsn.getText().trim() : "3004");
                p.setGstRate(cmbGst.getValue());
                p.setIsScheduleH1(chkScheduleH1.isSelected());
                p.setIsActive(true);
                p.setCreatedAt(java.time.LocalDateTime.now());
                p.setUpdatedAt(java.time.LocalDateTime.now());
                return productRepository.save(p);
            }
            return null;
        });

        Optional<Product> result = dialog.showAndWait();
        result.ifPresent(p -> {
            loadInventoryData();
            showInfo("Product Created", "Product " + p.getName() + " saved successfully.");
        });
    }

    @FXML
    public void handleOpenStockAdjustment() {
        FifoInventoryService.StockValuationItem selected = tblInventory.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showWarning("Select Batch", "Please select a batch from the table to adjust stock or write-off.");
            return;
        }

        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("Stock Adjustment / Write-Off");
        dialog.setHeaderText("Batch: " + selected.batchNumber + " (" + selected.productName + ")");

        ButtonType btnConfirmType = new ButtonType("Apply Adjustment", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnConfirmType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        Label lblCurrent = new Label(String.valueOf(selected.currentStock));
        TextField txtQuantityDelta = new TextField("-1");
        ComboBox<String> cmbReason = new ComboBox<>(FXCollections.observableArrayList(
            "EXPIRED_WRITEOFF", "DAMAGED_TRANSIT", "BREAKAGE_STORAGE", "PHYSICAL_COUNT_AUDIT", "SUPPLIER_RETURN"
        ));
        cmbReason.getSelectionModel().select(0);
        TextField txtNotes = new TextField("Physical verification adjustment");

        grid.add(new Label("Current Batch Stock:"), 0, 0);
        grid.add(lblCurrent, 1, 0);
        grid.add(new Label("Quantity Change (+/-):"), 0, 1);
        grid.add(txtQuantityDelta, 1, 1);
        grid.add(new Label("Adjustment Reason:"), 0, 2);
        grid.add(cmbReason, 1, 2);
        grid.add(new Label("Audit Notes:"), 0, 3);
        grid.add(txtNotes, 1, 3);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == btnConfirmType) {
                try {
                    int delta = Integer.parseInt(txtQuantityDelta.getText().trim());
                    String userId = (userSession.getCurrentUser() != null) ? userSession.getCurrentUser().getId() : "user_admin";
                    fifoInventoryService.adjustStock(
                        selected.batchId, delta, cmbReason.getValue(), txtNotes.getText(), userId
                    );
                    return true;
                } catch (Exception e) {
                    showWarning("Adjustment Error", e.getMessage());
                    return false;
                }
            }
            return false;
        });

        Optional<Boolean> res = dialog.showAndWait();
        res.ifPresent(ok -> {
            if (ok) {
                loadInventoryData();
                showInfo("Stock Adjusted", "Stock adjustment successfully recorded with audit log.");
            }
        });
    }

    @FXML
    public void handleExportExcel() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Stock Valuation Report");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Workbook (*.xlsx)", "*.xlsx"));
        chooser.setInitialFileName("Stock_Valuation_" + LocalDate.now() + ".xlsx");
        File file = chooser.showSaveDialog(tblInventory.getScene().getWindow());

        if (file != null) {
            try {
                byte[] bytes = excelExportService.exportStockValuation(filteredList);
                try (FileOutputStream fos = new FileOutputStream(file)) {
                    fos.write(bytes);
                }
                showInfo("Export Complete", "Stock valuation exported successfully to:\n" + file.getAbsolutePath());
            } catch (Exception e) {
                log.error("Failed to export Excel", e);
                showWarning("Export Failed", e.getMessage());
            }
        }
    }

    private void showInfo(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void showWarning(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}

