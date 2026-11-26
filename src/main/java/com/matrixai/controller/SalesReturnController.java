package com.matrixai.controller;

import com.matrixai.entity.Sale;
import com.matrixai.entity.SaleItem;
import com.matrixai.repository.SaleRepository;
import com.matrixai.security.UserSession;
import com.matrixai.service.SalesReturnService;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.util.converter.IntegerStringConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

@Component
public class SalesReturnController {

    private static final Logger log = LoggerFactory.getLogger(SalesReturnController.class);

    @FXML private TextField txtSearchInvoice;
    @FXML private Label lblInvoiceDetails;

    @FXML private TableView<ReturnItemModel> tblReturnItems;
    @FXML private TableColumn<ReturnItemModel, String> colMedicine;
    @FXML private TableColumn<ReturnItemModel, String> colBatch;
    @FXML private TableColumn<ReturnItemModel, Integer> colOriginalQty;
    @FXML private TableColumn<ReturnItemModel, Integer> colReturnQty;
    @FXML private TableColumn<ReturnItemModel, BigDecimal> colUnitPrice;
    @FXML private TableColumn<ReturnItemModel, BigDecimal> colRefundAmount;

    @FXML private ComboBox<String> cmbReturnReason;
    @FXML private TextField txtRemarks;
    @FXML private Label lblTotalRefund;

    private final SaleRepository saleRepository;
    private final SalesReturnService salesReturnService;
    private final UserSession userSession;

    private Sale currentSale;
    private final ObservableList<ReturnItemModel> returnItemsList = FXCollections.observableArrayList();

    public SalesReturnController(SaleRepository saleRepository,
                                 SalesReturnService salesReturnService,
                                 UserSession userSession) {
        this.saleRepository = saleRepository;
        this.salesReturnService = salesReturnService;
        this.userSession = userSession;
    }

    @FXML
    public void initialize() {
        cmbReturnReason.getItems().addAll(
            "PATIENT_DISCONTINUED_MEDICINE",
            "DOCTOR_CHANGED_PRESCRIPTION",
            "EXCESS_QUANTITY_PURCHASED",
            "DEFECTIVE_PACKAGING_REPORTED",
            "OTHER"
        );
        cmbReturnReason.getSelectionModel().select(0);

        setupTable();
    }

    private void setupTable() {
        tblReturnItems.setEditable(true);

        colMedicine.setCellValueFactory(new PropertyValueFactory<>("medicineName"));
        colBatch.setCellValueFactory(new PropertyValueFactory<>("batchNumber"));
        colOriginalQty.setCellValueFactory(new PropertyValueFactory<>("soldQty"));

        colReturnQty.setCellValueFactory(cellData -> cellData.getValue().returnQtyProperty().asObject());
        colReturnQty.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
        colReturnQty.setOnEditCommit(event -> {
            ReturnItemModel model = event.getRowValue();
            int newQty = event.getNewValue();
            if (newQty < 0) newQty = 0;
            if (newQty > model.soldQty) {
                showAlert("Invalid Quantity", "Return quantity cannot exceed sold quantity (" + model.soldQty + ").");
                newQty = model.soldQty;
            }
            model.setReturnQty(newQty);
            recalculateRefund();
        });

        colUnitPrice.setCellValueFactory(new PropertyValueFactory<>("unitPrice"));
        colRefundAmount.setCellValueFactory(new PropertyValueFactory<>("refundAmount"));

        tblReturnItems.setItems(returnItemsList);
    }

    @FXML
    public void handleSearchInvoice() {
        String invNo = txtSearchInvoice.getText() != null ? txtSearchInvoice.getText().trim() : "";
        if (invNo.isEmpty()) {
            showAlert("Invoice Number Required", "Please enter an invoice number to search.");
            return;
        }

        Optional<Sale> saleOpt = saleRepository.findByInvoiceNumber(invNo);
        if (saleOpt.isEmpty()) {
            showAlert("Invoice Not Found", "No sale invoice found matching: " + invNo);
            currentSale = null;
            lblInvoiceDetails.setText("");
            returnItemsList.clear();
            recalculateRefund();
            return;
        }

        currentSale = saleOpt.get();
        String cust = currentSale.getCustomer() != null ? currentSale.getCustomer().getName() : "Counter Walk-in";
        lblInvoiceDetails.setText("Sale: " + currentSale.getInvoiceNumber() + " | Customer: " + cust +
            " | Total: ₹ " + currentSale.getTotalAmount() + " | Date: " + currentSale.getCreatedAt().toLocalDate());

        returnItemsList.clear();
        for (SaleItem item : currentSale.getItems()) {
            returnItemsList.add(new ReturnItemModel(
                item,
                item.getProduct() != null ? item.getProduct().getName() : "Medicine",
                item.getBatch() != null ? item.getBatch().getBatchNumber() : "-",
                item.getQuantity(),
                0,
                item.getUnitPrice() != null ? item.getUnitPrice() : BigDecimal.ZERO
            ));
        }

        recalculateRefund();
    }

    private void recalculateRefund() {
        BigDecimal total = BigDecimal.ZERO;
        for (ReturnItemModel item : returnItemsList) {
            total = total.add(item.refundAmount);
        }
        lblTotalRefund.setText(String.format("₹ %.2f", total));
    }

    @FXML
    public void handleProcessReturn() {
        if (currentSale == null) {
            showAlert("No Invoice", "Please search and select a valid invoice first.");
            return;
        }

        BigDecimal refundTotal = BigDecimal.ZERO;
        for (ReturnItemModel item : returnItemsList) {
            refundTotal = refundTotal.add(item.refundAmount);
        }

        if (refundTotal.compareTo(BigDecimal.ZERO) <= 0) {
            showAlert("No Items Selected", "Please enter a return quantity (> 0) for at least one item.");
            return;
        }

        try {
            String userId = (userSession.getCurrentUser() != null) ? userSession.getCurrentUser().getId() : "user_admin";
            String reason = cmbReturnReason.getValue() + " - " + (txtRemarks.getText() != null ? txtRemarks.getText() : "");

            String returnId = salesReturnService.processReturn(
                currentSale.getId(),
                refundTotal.doubleValue(),
                reason,
                userId,
                userSession.getUserDisplayName(),
                userSession.getUserRole()
            );

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Sales Return Processed Successfully");
            alert.setHeaderText("Credit Note Generated (Return ID: " + returnId + ")");
            alert.setContentText("Total Refund Amount: ₹ " + refundTotal +
                "\nBatch inventory restored successfully." +
                "\nAccounting Credit Note posted to General Ledger.");
            alert.showAndWait();

            handleSearchInvoice();

        } catch (Exception e) {
            log.error("Failed to process sales return", e);
            showAlert("Return Processing Error", e.getMessage());
        }
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    public static class ReturnItemModel {
        public final SaleItem saleItem;
        public final String medicineName;
        public final String batchNumber;
        public final int soldQty;
        private final SimpleIntegerProperty returnQty;
        public final BigDecimal unitPrice;
        public BigDecimal refundAmount = BigDecimal.ZERO;

        public ReturnItemModel(SaleItem saleItem, String medicineName, String batchNumber,
                               int soldQty, int returnQty, BigDecimal unitPrice) {
            this.saleItem = saleItem;
            this.medicineName = medicineName;
            this.batchNumber = batchNumber;
            this.soldQty = soldQty;
            this.returnQty = new SimpleIntegerProperty(returnQty);
            this.unitPrice = unitPrice;
            updateRefund();
        }

        public void updateRefund() {
            this.refundAmount = unitPrice.multiply(BigDecimal.valueOf(returnQty.get()));
        }

        public String getMedicineName() { return medicineName; }
        public String getBatchNumber() { return batchNumber; }
        public int getSoldQty() { return soldQty; }
        public int getReturnQty() { return returnQty.get(); }
        public void setReturnQty(int q) { this.returnQty.set(q); updateRefund(); }
        public SimpleIntegerProperty returnQtyProperty() { return returnQty; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public BigDecimal getRefundAmount() { return refundAmount; }
    }
}
