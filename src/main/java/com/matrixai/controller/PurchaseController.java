package com.matrixai.controller;

import com.matrixai.entity.Product;
import com.matrixai.entity.Vendor;
import com.matrixai.repository.ProductRepository;
import com.matrixai.repository.VendorRepository;
import com.matrixai.security.UserSession;
import com.matrixai.service.PurchaseInwardService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Component
public class PurchaseController {

    private static final Logger log = LoggerFactory.getLogger(PurchaseController.class);

    @FXML private ComboBox<Vendor> cmbVendors;
    @FXML private TextField txtInvoiceNumber;
    @FXML private DatePicker dtInvoiceDate;
    @FXML private ComboBox<String> cmbPaymentStatus;

    @FXML private TableView<PurchaseLineItemModel> tblPurchaseItems;
    @FXML private TableColumn<PurchaseLineItemModel, String> colMedicine;
    @FXML private TableColumn<PurchaseLineItemModel, String> colBatchNo;
    @FXML private TableColumn<PurchaseLineItemModel, String> colExpiry;
    @FXML private TableColumn<PurchaseLineItemModel, Integer> colQty;
    @FXML private TableColumn<PurchaseLineItemModel, Integer> colFreeQty;
    @FXML private TableColumn<PurchaseLineItemModel, BigDecimal> colBuyRate;
    @FXML private TableColumn<PurchaseLineItemModel, BigDecimal> colMrp;
    @FXML private TableColumn<PurchaseLineItemModel, BigDecimal> colGstRate;
    @FXML private TableColumn<PurchaseLineItemModel, BigDecimal> colLineTotal;
    @FXML private TableColumn<PurchaseLineItemModel, Void> colAction;

    @FXML private Label lblSubtotal;
    @FXML private Label lblCgst;
    @FXML private Label lblSgst;
    @FXML private Label lblTotalAmount;

    private final VendorRepository vendorRepository;
    private final ProductRepository productRepository;
    private final PurchaseInwardService purchaseInwardService;
    private final UserSession userSession;

    private final ObservableList<PurchaseLineItemModel> itemsList = FXCollections.observableArrayList();

    public PurchaseController(VendorRepository vendorRepository,
                              ProductRepository productRepository,
                              PurchaseInwardService purchaseInwardService,
                              UserSession userSession) {
        this.vendorRepository = vendorRepository;
        this.productRepository = productRepository;
        this.purchaseInwardService = purchaseInwardService;
        this.userSession = userSession;
    }

    @FXML
    public void initialize() {
        if (userSession != null && userSession.isStaff()) {
            throw new SecurityException("ACCESS DENIED: Staff role is not authorized to access purchase invoices or inward entry.");
        }
        setupVendors();
        setupTable();
        dtInvoiceDate.setValue(LocalDate.now());
        cmbPaymentStatus.getItems().addAll("PAID", "CREDIT", "PARTIAL");
        cmbPaymentStatus.getSelectionModel().select(0);
    }

    private void setupVendors() {
        List<Vendor> vendors = vendorRepository.findAll();
        cmbVendors.getItems().setAll(vendors);
        cmbVendors.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Vendor item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.getCompanyName() + (item.getGstin() != null ? " (" + item.getGstin() + ")" : ""));
            }
        });
        cmbVendors.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Vendor item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.getCompanyName() + (item.getGstin() != null ? " (" + item.getGstin() + ")" : ""));
            }
        });
        if (!vendors.isEmpty()) {
            cmbVendors.getSelectionModel().select(0);
        }
    }

    private void setupTable() {
        colMedicine.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colBatchNo.setCellValueFactory(new PropertyValueFactory<>("batchNumber"));
        colExpiry.setCellValueFactory(new PropertyValueFactory<>("expiryDateStr"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colFreeQty.setCellValueFactory(new PropertyValueFactory<>("freeQuantity"));
        colBuyRate.setCellValueFactory(new PropertyValueFactory<>("purchaseRate"));
        colMrp.setCellValueFactory(new PropertyValueFactory<>("mrp"));
        colGstRate.setCellValueFactory(new PropertyValueFactory<>("gstRate"));
        colLineTotal.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));

        colAction.setCellFactory(col -> new TableCell<>() {
            private final Button btnDel = new Button("✕");
            {
                btnDel.setStyle("-fx-background-color: #EF4444; -fx-text-fill: white; -fx-cursor: hand; -fx-padding: 2 8;");
                btnDel.setOnAction(e -> {
                    itemsList.remove(getIndex());
                    recalculateTotals();
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btnDel);
            }
        });

        tblPurchaseItems.setItems(itemsList);
    }

    @FXML
    public void handleAddNewItemRow() {
        Dialog<PurchaseLineItemModel> dialog = new Dialog<>();
        dialog.setTitle("Add Inward Medicine Batch");
        dialog.setHeaderText("Enter details from distributor purchase challan / invoice");

        ButtonType btnAddType = new ButtonType("Add Line", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnAddType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        ComboBox<Product> cmbProduct = new ComboBox<>(FXCollections.observableArrayList(productRepository.findAll()));
        cmbProduct.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Product item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.getName() + " (" + item.getDosageForm() + ")");
            }
        });
        cmbProduct.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Product item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.getName() + " (" + item.getDosageForm() + ")");
            }
        });
        if (!cmbProduct.getItems().isEmpty()) cmbProduct.getSelectionModel().select(0);

        TextField txtBatch = new TextField();
        txtBatch.setPromptText("BATCH-1234");
        DatePicker dtExpiry = new DatePicker(LocalDate.now().plusYears(2));
        TextField txtQty = new TextField("10");
        TextField txtFreeQty = new TextField("0");
        TextField txtBuyRate = new TextField("50.00");
        TextField txtMrp = new TextField("75.00");

        grid.add(new Label("Select Medicine:"), 0, 0);
        grid.add(cmbProduct, 1, 0);
        grid.add(new Label("Batch Number:"), 0, 1);
        grid.add(txtBatch, 1, 1);
        grid.add(new Label("Expiry Date:"), 0, 2);
        grid.add(dtExpiry, 1, 2);
        grid.add(new Label("Billed Qty:"), 0, 3);
        grid.add(txtQty, 1, 3);
        grid.add(new Label("Free / Scheme Qty:"), 0, 4);
        grid.add(txtFreeQty, 1, 4);
        grid.add(new Label("Purchase Cost / Unit (₹):"), 0, 5);
        grid.add(txtBuyRate, 1, 5);
        grid.add(new Label("MRP (₹):"), 0, 6);
        grid.add(txtMrp, 1, 6);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == btnAddType) {
                Product p = cmbProduct.getValue();
                if (p == null || txtBatch.getText().trim().isEmpty() || dtExpiry.getValue() == null) {
                    return null;
                }
                int qty = Integer.parseInt(txtQty.getText().trim());
                int free = Integer.parseInt(txtFreeQty.getText().trim());
                BigDecimal buy = new BigDecimal(txtBuyRate.getText().trim());
                BigDecimal mrp = new BigDecimal(txtMrp.getText().trim());

                return new PurchaseLineItemModel(
                    p, txtBatch.getText().trim(), dtExpiry.getValue(),
                    qty, free, buy, mrp, p.getGstRate()
                );
            }
            return null;
        });

        Optional<PurchaseLineItemModel> res = dialog.showAndWait();
        res.ifPresent(m -> {
            itemsList.add(m);
            recalculateTotals();
        });
    }

    private void recalculateTotals() {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal cgst = BigDecimal.ZERO;
        BigDecimal sgst = BigDecimal.ZERO;

        for (PurchaseLineItemModel item : itemsList) {
            subtotal = subtotal.add(item.taxableAmount);
            cgst = cgst.add(item.cgst);
            sgst = sgst.add(item.sgst);
        }

        BigDecimal total = subtotal.add(cgst).add(sgst);
        lblSubtotal.setText(String.format("₹ %.2f", subtotal));
        lblCgst.setText(String.format("₹ %.2f", cgst));
        lblSgst.setText(String.format("₹ %.2f", sgst));
        lblTotalAmount.setText(String.format("₹ %.2f", total));
    }

    @FXML
    public void handleSavePurchase() {
        Vendor vendor = cmbVendors.getValue();
        String invNo = txtInvoiceNumber.getText() != null ? txtInvoiceNumber.getText().trim() : "";
        LocalDate invDate = dtInvoiceDate.getValue();

        if (vendor == null) {
            showAlert("Supplier Required", "Please select a supplier / vendor.");
            return;
        }
        if (invNo.isEmpty()) {
            showAlert("Invoice Number Required", "Please enter the supplier invoice number.");
            return;
        }
        if (itemsList.isEmpty()) {
            showAlert("No Inward Items", "Please add at least one medicine batch.");
            return;
        }

        try {
            PurchaseInwardService.InwardInvoiceRequest req = new PurchaseInwardService.InwardInvoiceRequest();
            req.vendorId = vendor.getId();
            req.financialYearId = userSession.getActiveFinancialYear() != null ? userSession.getActiveFinancialYear().getId() : "fy_2026";
            req.invoiceNumber = invNo;
            req.invoiceDate = invDate != null ? invDate.atStartOfDay() : java.time.LocalDateTime.now();

            BigDecimal subtotal = BigDecimal.ZERO;
            BigDecimal cgst = BigDecimal.ZERO;
            BigDecimal sgst = BigDecimal.ZERO;

            for (PurchaseLineItemModel m : itemsList) {
                PurchaseInwardService.InwardItemDto dto = new PurchaseInwardService.InwardItemDto();
                dto.productId = m.product.getId();
                dto.name = m.product.getName();
                dto.manufacturer = m.product.getManufacturer();
                dto.category = m.product.getCategory();
                dto.form = m.product.getForm();
                dto.hsnCode = m.product.getHsnCode();
                dto.taxRate = BigDecimal.valueOf(m.product.getTaxRate() != null ? m.product.getTaxRate() : 12.0);
                dto.batchNumber = m.batchNumber;
                dto.expiryDate = m.expiryDate.atStartOfDay();
                dto.mrp = m.mrp;
                dto.purchasePrice = m.purchaseRate;
                dto.currentStock = m.quantity + m.freeQuantity;
                dto.locationRack = "RACK-A";
                req.items.add(dto);

                subtotal = subtotal.add(m.taxableAmount);
                cgst = cgst.add(m.cgst);
                sgst = sgst.add(m.sgst);
            }

            BigDecimal total = subtotal.add(cgst).add(sgst);
            req.totalAmount = total;
            req.roundOff = BigDecimal.ZERO;

            String userId = (userSession.getCurrentUser() != null) ? userSession.getCurrentUser().getId() : "user_admin";
            String purchaseId = purchaseInwardService.processPurchaseInvoice(
                req, userId, userSession.getUserDisplayName(), userSession.getUserRole()
            );

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Purchase Saved Successfully");
            alert.setHeaderText("Inward Invoice: " + invNo + " (Ref: " + purchaseId + ")");
            alert.setContentText("Total Value: ₹ " + total +
                "\nInput ITC CGST: ₹ " + cgst +
                "\nInput ITC SGST: ₹ " + sgst +
                "\nStock updated in inventory and General Ledger updated.");
            alert.showAndWait();

            handleClearForm();

        } catch (Exception e) {
            log.error("Failed to save inward purchase", e);
            showAlert("Purchase Error", e.getMessage());
        }
    }

    @FXML
    public void handleClearForm() {
        txtInvoiceNumber.clear();
        itemsList.clear();
        recalculateTotals();
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    public static class PurchaseLineItemModel {
        public final Product product;
        public final String batchNumber;
        public final LocalDate expiryDate;
        public final int quantity;
        public final int freeQuantity;
        public final BigDecimal purchaseRate;
        public final BigDecimal mrp;
        public final BigDecimal gstRate;

        public final BigDecimal taxableAmount;
        public final BigDecimal cgst;
        public final BigDecimal sgst;
        public final BigDecimal totalAmount;

        public PurchaseLineItemModel(Product product, String batchNumber, LocalDate expiryDate,
                                     int quantity, int freeQuantity, BigDecimal purchaseRate,
                                     BigDecimal mrp, BigDecimal gstRate) {
            this.product = product;
            this.batchNumber = batchNumber;
            this.expiryDate = expiryDate;
            this.quantity = quantity;
            this.freeQuantity = freeQuantity;
            this.purchaseRate = purchaseRate;
            this.mrp = mrp;
            this.gstRate = gstRate;

            this.taxableAmount = purchaseRate.multiply(BigDecimal.valueOf(quantity));
            BigDecimal hundred = BigDecimal.valueOf(100);
            BigDecimal totalTax = taxableAmount.multiply(gstRate).divide(hundred, 2, RoundingMode.HALF_UP);
            this.cgst = totalTax.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
            this.sgst = totalTax.subtract(this.cgst);
            this.totalAmount = taxableAmount.add(totalTax);
        }

        public String getProductName() { return product.getName(); }
        public String getBatchNumber() { return batchNumber; }
        public String getExpiryDateStr() { return expiryDate != null ? expiryDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "-"; }
        public int getQuantity() { return quantity; }
        public int getFreeQuantity() { return freeQuantity; }
        public BigDecimal getPurchaseRate() { return purchaseRate; }
        public BigDecimal getMrp() { return mrp; }
        public BigDecimal getGstRate() { return gstRate; }
        public BigDecimal getTotalAmount() { return totalAmount; }
    }
}
