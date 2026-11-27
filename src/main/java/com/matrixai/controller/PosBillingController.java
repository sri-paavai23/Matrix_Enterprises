package com.matrixai.controller;

import com.matrixai.entity.*;
import com.matrixai.reporting.EscPosThermalPrinter;
import com.matrixai.repository.CustomerRepository;
import com.matrixai.repository.ProductRepository;
import com.matrixai.repository.SaleRepository;
import com.matrixai.security.UserSession;
import com.matrixai.service.FifoInventoryService;
import com.matrixai.service.PosBillingService;
import javafx.application.Platform;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Component
public class PosBillingController {

    private static final Logger log = LoggerFactory.getLogger(PosBillingController.class);
    private static final DateTimeFormatter EXP_FMT = DateTimeFormatter.ofPattern("MM/yy");

    @FXML private TextField txtSearchProduct;
    @FXML private TextField txtQuantity;
    @FXML private Button btnAddSelected;
    @FXML private Label lblScheduleH1Alert;

    // Search Results Table (Stock column completely removed from UI)
    @FXML private TableView<SearchResultModel> tblSearchResults;
    @FXML private TableColumn<SearchResultModel, String> colSearchName;
    @FXML private TableColumn<SearchResultModel, String> colSearchForm;
    @FXML private TableColumn<SearchResultModel, String> colSearchBatch;
    @FXML private TableColumn<SearchResultModel, String> colSearchExp;
    @FXML private TableColumn<SearchResultModel, BigDecimal> colSearchMrp;
    @FXML private TableColumn<SearchResultModel, String> colSearchRack;

    private boolean isCounterSaleMode = false;
    private SearchResultModel stagedSearchItem = null;

    // Cart Table (Stock and Rate columns completely removed from UI; Qty and Disc % directly editable)
    @FXML private TableView<CartLineModel> tblCart;
    @FXML private TableColumn<CartLineModel, Number> colCartIndex;
    @FXML private TableColumn<CartLineModel, String> colCartName;
    @FXML private TableColumn<CartLineModel, String> colCartBatch;
    @FXML private TableColumn<CartLineModel, String> colCartExp;
    @FXML private TableColumn<CartLineModel, Integer> colCartQty;
    @FXML private TableColumn<CartLineModel, BigDecimal> colCartMrp;
    @FXML private TableColumn<CartLineModel, BigDecimal> colCartDisc;
    @FXML private TableColumn<CartLineModel, BigDecimal> colCartGst;
    @FXML private TableColumn<CartLineModel, BigDecimal> colCartTotal;
    @FXML private TableColumn<CartLineModel, Void> colCartAction;

    // Customer & Prescriber
    @FXML private TextField txtDoctorName;
    @FXML private TextField txtDoctorRegNo;
    @FXML private TextField txtCustomerPhone;
    @FXML private TextField txtCustomerName;

    // Financial Totals
    @FXML private Label lblSubtotal;
    @FXML private Label lblCgst;
    @FXML private Label lblSgst;
    @FXML private Label lblRoundOff;
    @FXML private Label lblGrandTotal;
    @FXML private Label lblBillStatus;

    @FXML private Button btnCashCheckout;
    @FXML private Button btnUpiCheckout;
    @FXML private Button btnClearBill;

    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final SaleRepository saleRepository;
    private final PosBillingService posBillingService;
    private final FifoInventoryService fifoInventoryService;
    private final EscPosThermalPrinter thermalPrinter;
    private final UserSession userSession;

    private final ObservableList<SearchResultModel> searchResults = FXCollections.observableArrayList();
    private final ObservableList<CartLineModel> cartLines = FXCollections.observableArrayList();

    public PosBillingController(ProductRepository productRepository,
                                CustomerRepository customerRepository,
                                SaleRepository saleRepository,
                                PosBillingService posBillingService,
                                FifoInventoryService fifoInventoryService,
                                EscPosThermalPrinter thermalPrinter,
                                UserSession userSession) {
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.saleRepository = saleRepository;
        this.posBillingService = posBillingService;
        this.fifoInventoryService = fifoInventoryService;
        this.thermalPrinter = thermalPrinter;
        this.userSession = userSession;
    }

    @FXML
    public void initialize() {
        if (txtQuantity != null) {
            txtQuantity.setText("1");
        }

        setupSearchTable();
        setupCartTable();
        setupSearchFieldListener();
        setupKeyNavigation();

        Platform.runLater(() -> {
            if (txtSearchProduct != null) {
                txtSearchProduct.requestFocus();
            }
        });
    }

    private void setupSearchTable() {
        colSearchName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colSearchForm.setCellValueFactory(new PropertyValueFactory<>("dosageForm"));
        colSearchBatch.setCellValueFactory(new PropertyValueFactory<>("batchNumber"));
        colSearchExp.setCellValueFactory(new PropertyValueFactory<>("expiryFormatted"));
        colSearchMrp.setCellValueFactory(new PropertyValueFactory<>("mrp"));
        colSearchMrp.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) {
                    setText(null);
                } else {
                    setText(String.format("₹ %.2f", val));
                    setAlignment(Pos.CENTER_RIGHT);
                }
            }
        });
        colSearchRack.setCellValueFactory(new PropertyValueFactory<>("rackLocation"));

        tblSearchResults.setItems(searchResults);
        tblSearchResults.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                handleSearchProductEnter();
            }
        });
    }

    public void setCounterSaleMode(boolean counterSale) {
        this.isCounterSaleMode = counterSale;
    }

    public boolean isCounterSaleMode() {
        return isCounterSaleMode;
    }

    private void setupCartTable() {
        tblCart.setEditable(true);

        colCartIndex.setCellValueFactory(cellData -> new SimpleIntegerProperty(cartLines.indexOf(cellData.getValue()) + 1));
        colCartName.setCellValueFactory(new PropertyValueFactory<>("displayName"));
        colCartBatch.setCellValueFactory(new PropertyValueFactory<>("batchNumber"));
        colCartExp.setCellValueFactory(new PropertyValueFactory<>("expiryFormatted"));

        // 1. Quantity column: directly editable with strict stock bounds validation
        colCartQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colCartQty.setCellFactory(col -> new TableCell<CartLineModel, Integer>() {
            private final TextField textField = new TextField();

            {
                textField.setAlignment(Pos.CENTER);
                textField.setStyle("-fx-pref-width: 70px; -fx-min-width: 60px; -fx-font-size: 14px; -fx-font-weight: 900; -fx-text-fill: #0F172A; -fx-background-color: #FFFFFF; -fx-border-color: #0D9488; -fx-border-width: 2px; -fx-border-radius: 6px; -fx-padding: 3px 4px;");
                textField.setOnAction(e -> commitInput());
                textField.focusedProperty().addListener((obs, wasFocused, isNowFocused) -> {
                    if (!isNowFocused && isEditing()) {
                        commitInput();
                    }
                });
                textField.setOnKeyPressed(e -> {
                    if (e.getCode() == KeyCode.ESCAPE) {
                        cancelEdit();
                    }
                });
            }

            private void commitInput() {
                CartLineModel line = getTableRow() != null ? getTableRow().getItem() : null;
                if (line == null) {
                    cancelEdit();
                    return;
                }
                String text = textField.getText();
                try {
                    int newQty = Integer.parseInt(text != null ? text.trim() : "1");
                    if (newQty <= 0) {
                        showAlert("Invalid Quantity", "Quantity must be greater than zero.");
                        cancelEdit();
                        return;
                    }
                    if (newQty > line.getAvailableStock()) {
                        showAlert("Stock Limit Exceeded",
                            "Requested quantity " + newQty + " exceeds available stock (" + line.getAvailableStock() + ").");
                        cancelEdit();
                        return;
                    }
                    line.setQuantity(newQty);
                    commitEdit(newQty);
                    recalculateTotals();
                    getTableView().refresh();
                } catch (NumberFormatException ex) {
                    showAlert("Invalid Input", "Quantity must be a valid integer.");
                    cancelEdit();
                }
            }

            @Override
            public void startEdit() {
                super.startEdit();
                if (getItem() != null) {
                    textField.setText(String.valueOf(getItem()));
                    setGraphic(textField);
                    setText(null);
                    Platform.runLater(() -> {
                        textField.selectAll();
                        textField.requestFocus();
                    });
                }
            }

            @Override
            public void cancelEdit() {
                super.cancelEdit();
                setText(getItem() != null ? String.valueOf(getItem()) : "");
                setStyle("-fx-font-size: 14px; -fx-font-weight: 900; -fx-text-fill: #0F172A; -fx-alignment: CENTER;");
                setGraphic(null);
            }

            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else if (isEditing()) {
                    textField.setText(String.valueOf(item));
                    setGraphic(textField);
                    setText(null);
                } else {
                    setText(String.valueOf(item));
                    setGraphic(null);
                    setAlignment(Pos.CENTER);
                    setStyle("-fx-font-size: 14px; -fx-font-weight: 900; -fx-text-fill: #0F172A; -fx-alignment: CENTER;");
                }
            }
        });

        // 2. MRP column
        colCartMrp.setCellValueFactory(new PropertyValueFactory<>("mrp"));
        colCartMrp.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) {
                    setText(null);
                } else {
                    setText(String.format("₹ %.2f", val));
                    setAlignment(Pos.CENTER_RIGHT);
                }
            }
        });

        // 3. Discount (%) column: directly editable with 0% to 100% range validation
        colCartDisc.setCellValueFactory(new PropertyValueFactory<>("discountPercent"));
        colCartDisc.setCellFactory(col -> new TableCell<CartLineModel, BigDecimal>() {
            private final TextField textField = new TextField();

            {
                textField.setAlignment(Pos.CENTER_RIGHT);
                textField.setStyle("-fx-pref-width: 65px; -fx-min-width: 55px; -fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #0F172A; -fx-background-color: #FFFFFF; -fx-border-color: #0D9488; -fx-border-width: 1.5px; -fx-border-radius: 4px; -fx-padding: 3px 4px;");
                textField.setOnAction(e -> commitInput());
                textField.focusedProperty().addListener((obs, wasFocused, isNowFocused) -> {
                    if (!isNowFocused && isEditing()) {
                        commitInput();
                    }
                });
                textField.setOnKeyPressed(e -> {
                    if (e.getCode() == KeyCode.ESCAPE) {
                        cancelEdit();
                    }
                });
            }

            private void commitInput() {
                CartLineModel line = getTableRow() != null ? getTableRow().getItem() : null;
                if (line == null) {
                    cancelEdit();
                    return;
                }
                String text = textField.getText();
                try {
                    String clean = text != null ? text.trim().replace("%", "") : "0";
                    BigDecimal newDisc = new BigDecimal(clean);
                    if (newDisc.compareTo(BigDecimal.ZERO) < 0 || newDisc.compareTo(BigDecimal.valueOf(100)) > 0) {
                        showAlert("Invalid Discount", "Discount percentage must be between 0% and 100%.");
                        cancelEdit();
                        return;
                    }
                    line.setDiscountPercent(newDisc);
                    commitEdit(newDisc);
                    recalculateTotals();
                    getTableView().refresh();
                } catch (Exception ex) {
                    showAlert("Invalid Input", "Discount must be a valid numeric percentage.");
                    cancelEdit();
                }
            }

            @Override
            public void startEdit() {
                super.startEdit();
                if (getItem() != null) {
                    textField.setText(getItem().toPlainString());
                    setGraphic(textField);
                    setText(null);
                    Platform.runLater(() -> {
                        textField.selectAll();
                        textField.requestFocus();
                    });
                }
            }

            @Override
            public void cancelEdit() {
                super.cancelEdit();
                setText(getItem() != null ? String.format("%.1f%%", getItem()) : "");
                setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #0F172A; -fx-alignment: CENTER_RIGHT;");
                setGraphic(null);
            }

            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else if (isEditing()) {
                    textField.setText(item.toPlainString());
                    setGraphic(textField);
                    setText(null);
                } else {
                    setText(String.format("%.1f%%", item));
                    setGraphic(null);
                    setAlignment(Pos.CENTER_RIGHT);
                    setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #0F172A; -fx-alignment: CENTER_RIGHT;");
                }
            }
        });

        // 4. GST (%) column
        colCartGst.setCellValueFactory(new PropertyValueFactory<>("gstRate"));
        colCartGst.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) {
                    setText(null);
                } else {
                    setText(String.format("%.1f%%", val));
                    setAlignment(Pos.CENTER_RIGHT);
                }
            }
        });

        // 5. Total Amount column
        colCartTotal.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));
        colCartTotal.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) {
                    setText(null);
                } else {
                    setText(String.format("₹ %.2f", val));
                    setAlignment(Pos.CENTER_RIGHT);
                    setStyle("-fx-font-weight: bold;");
                }
            }
        });

        // Delete button column
        colCartAction.setCellFactory(param -> new TableCell<>() {
            private final Button btnDelete = new Button("✕");
            {
                btnDelete.setStyle("-fx-background-color: #EF4444; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 2 8;");
                btnDelete.setOnAction(e -> {
                    CartLineModel line = getTableView().getItems().get(getIndex());
                    cartLines.remove(line);
                    recalculateTotals();
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btnDelete);
            }
        });

        tblCart.setItems(cartLines);
    }

    private void setupSearchFieldListener() {
        txtSearchProduct.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.trim().length() < 2) {
                searchResults.clear();
                tblSearchResults.setVisible(false);
            } else {
                performProductSearch(newVal.trim());
            }
        });

        txtSearchProduct.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                handleSearchProductEnter();
            } else if (event.getCode() == KeyCode.DOWN) {
                if (!searchResults.isEmpty()) {
                    tblSearchResults.requestFocus();
                    tblSearchResults.getSelectionModel().select(0);
                }
            }
        });

        if (txtQuantity != null) {
            txtQuantity.setOnKeyPressed(event -> {
                if (event.getCode() == KeyCode.ENTER) {
                    handleCommitQuantityAndAdd();
                } else if (event.getCode() == KeyCode.ESCAPE) {
                    stagedSearchItem = null;
                    txtQuantity.setText("1");
                    txtSearchProduct.clear();
                    tblSearchResults.setVisible(false);
                    Platform.runLater(() -> txtSearchProduct.requestFocus());
                }
            });
        }
    }

    private void setupKeyNavigation() {
        tblSearchResults.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                handleSearchProductEnter();
            } else if (event.getCode() == KeyCode.ESCAPE) {
                tblSearchResults.setVisible(false);
                txtSearchProduct.requestFocus();
            }
        });
    }

    private void performProductSearch(String query) {
        searchResults.clear();
        List<Product> products = productRepository.searchActiveProducts(query);
        for (Product product : products) {
            List<Batch> fifoBatches = fifoInventoryService.findActiveUnexpiredBatchesFifo(product.getId());
            if (!fifoBatches.isEmpty()) {
                Batch bestBatch = fifoBatches.get(0);
                searchResults.add(new SearchResultModel(
                    product, bestBatch,
                    product.getName() + (product.isScheduleH1() ? " [H1]" : ""),
                    product.getDosageForm(),
                    bestBatch.getBatchNumber(),
                    bestBatch.getExpiryDate() != null ? bestBatch.getExpiryDate().format(EXP_FMT) : "-",
                    bestBatch.getCurrentStock(),
                    bestBatch.getMrpBigDecimal(),
                    bestBatch.getRackLocation()
                ));
            }
        }
        tblSearchResults.setVisible(!searchResults.isEmpty());
        if (!searchResults.isEmpty()) {
            tblSearchResults.getSelectionModel().select(0);
        }
    }

    /**
     * Keyboard Workflow Step 1 & 2:
     * User presses ENTER on search field or search table -> Stages the selected medicine and moves focus to Quantity field.
     */
    private void handleSearchProductEnter() {
        SearchResultModel selected = tblSearchResults.getSelectionModel().getSelectedItem();
        if (selected == null && !searchResults.isEmpty()) {
            selected = searchResults.get(0);
        }

        if (selected == null) {
            return;
        }

        stageProductAndFocusQty(selected);
    }

    private void stageProductAndFocusQty(SearchResultModel item) {
        this.stagedSearchItem = item;
        if (txtQuantity != null) {
            txtQuantity.setText("1");
            Platform.runLater(() -> {
                txtQuantity.requestFocus();
                txtQuantity.selectAll();
            });
        } else {
            handleCommitQuantityAndAdd();
        }
    }

    /**
     * Keyboard Workflow Step 4, 5 & 6:
     * User enters required quantity in txtQuantity and presses ENTER:
     * 1. Validates quantity against internal inventory stock.
     * 2. Adds to billing cart.
     * 3. Recalculates all line and invoice totals.
     * 4. Automatically clears search field and returns focus to search field for continuous keyboard entry.
     */
    private void handleCommitQuantityAndAdd() {
        if (stagedSearchItem == null) {
            SearchResultModel selected = tblSearchResults.getSelectionModel().getSelectedItem();
            if (selected == null && !searchResults.isEmpty()) {
                selected = searchResults.get(0);
            }
            if (selected == null) {
                txtSearchProduct.requestFocus();
                return;
            }
            stagedSearchItem = selected;
        }

        String qtyStr = (txtQuantity != null && txtQuantity.getText() != null && !txtQuantity.getText().trim().isEmpty())
            ? txtQuantity.getText().trim() : "1";

        int qty;
        try {
            qty = Integer.parseInt(qtyStr);
            if (qty <= 0) {
                showAlert("Invalid Quantity", "Quantity must be greater than zero.");
                if (txtQuantity != null) {
                    txtQuantity.selectAll();
                    txtQuantity.requestFocus();
                }
                return;
            }
        } catch (NumberFormatException e) {
            showAlert("Invalid Quantity", "Please enter a valid numeric quantity.");
            if (txtQuantity != null) {
                txtQuantity.selectAll();
                txtQuantity.requestFocus();
            }
            return;
        }

        final SearchResultModel itemToAdd = stagedSearchItem;

        // Check if item is already in cart
        Optional<CartLineModel> existing = cartLines.stream()
            .filter(c -> c.batch.getId().equals(itemToAdd.batch.getId()))
            .findFirst();

        if (existing.isPresent()) {
            CartLineModel line = existing.get();
            int newTotalQty = line.getQuantity() + qty;
            if (newTotalQty <= line.getAvailableStock()) {
                line.setQuantity(newTotalQty);
            } else {
                showAlert("Stock Limit Reached",
                    "Available stock for batch " + itemToAdd.batchNumber + " is " + line.getAvailableStock() +
                    ". Currently in cart: " + line.getQuantity() + ", Requested addition: " + qty);
                if (txtQuantity != null) {
                    txtQuantity.selectAll();
                    txtQuantity.requestFocus();
                }
                return;
            }
        } else {
            if (qty > itemToAdd.currentStock) {
                showAlert("Stock Limit Reached",
                    "Available stock for batch " + itemToAdd.batchNumber + " is " + itemToAdd.currentStock +
                    ". Requested: " + qty);
                if (txtQuantity != null) {
                    txtQuantity.selectAll();
                    txtQuantity.requestFocus();
                }
                return;
            }

            CartLineModel newLine = new CartLineModel(
                itemToAdd.product,
                itemToAdd.batch,
                itemToAdd.displayName,
                itemToAdd.batchNumber,
                itemToAdd.expiryFormatted,
                itemToAdd.currentStock,
                qty,
                itemToAdd.mrp,
                BigDecimal.ZERO,
                itemToAdd.product.getGstRate()
            );
            cartLines.add(newLine);
        }

        // Reset stage and search fields
        stagedSearchItem = null;
        if (txtQuantity != null) {
            txtQuantity.setText("1");
        }
        txtSearchProduct.clear();
        searchResults.clear();
        tblSearchResults.setVisible(false);
        recalculateTotals();

        // Step 5 & 6: Automatically return focus to the Medicine Search field
        Platform.runLater(() -> txtSearchProduct.requestFocus());
    }

    @FXML
    public void handleAddSearchResult() {
        if (stagedSearchItem == null) {
            SearchResultModel selected = tblSearchResults.getSelectionModel().getSelectedItem();
            if (selected == null && !searchResults.isEmpty()) {
                selected = searchResults.get(0);
            }
            if (selected != null) {
                stagedSearchItem = selected;
            }
        }
        handleCommitQuantityAndAdd();
    }

    private void recalculateTotals() {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal cgstTotal = BigDecimal.ZERO;
        BigDecimal sgstTotal = BigDecimal.ZERO;
        boolean hasH1 = false;

        for (CartLineModel line : cartLines) {
            line.recalculate();
            subtotal = subtotal.add(line.taxableAmount);
            cgstTotal = cgstTotal.add(line.cgst);
            sgstTotal = sgstTotal.add(line.sgst);

            if (line.product.isScheduleH1()) {
                hasH1 = true;
            }
        }

        lblScheduleH1Alert.setVisible(hasH1);

        BigDecimal rawTotal = subtotal.add(cgstTotal).add(sgstTotal);
        BigDecimal roundedTotal = rawTotal.setScale(0, RoundingMode.HALF_UP);
        BigDecimal roundOff = roundedTotal.subtract(rawTotal);

        lblSubtotal.setText(String.format("₹ %.2f", subtotal));
        lblCgst.setText(String.format("₹ %.2f", cgstTotal));
        lblSgst.setText(String.format("₹ %.2f", sgstTotal));
        lblRoundOff.setText(String.format("₹ %.2f", roundOff));
        lblGrandTotal.setText(String.format("₹ %.2f", roundedTotal));
    }

    @FXML public void handleCashCheckout() { processCheckout("CASH"); }
    @FXML public void handleUpiCheckout() { processCheckout("UPI"); }

    private void processCheckout(String paymentMethod) {
        if (cartLines.isEmpty()) {
            showAlert("Cart Empty", "Please add at least one medicine before checkout.");
            txtSearchProduct.requestFocus();
            return;
        }

        boolean hasH1 = cartLines.stream().anyMatch(l -> l.product.isScheduleH1());
        String docName = txtDoctorName.getText() != null ? txtDoctorName.getText().trim() : "";
        String docRegNo = txtDoctorRegNo.getText() != null ? txtDoctorRegNo.getText().trim() : "";

        if (hasH1) {
            if (docName.isEmpty() || docRegNo.isEmpty()) {
                showAlert("Schedule H1 Compliance Mandate",
                    "The bill contains Schedule H1 drug(s)!\n\n" +
                    "Under Drugs & Cosmetics Rules Form 35, Registered Medical Practitioner (Doctor) Name " +
                    "and Medical Council Registration Number are MANDATORY.");
                txtDoctorName.requestFocus();
                return;
            }
        }

        try {
            Customer customer = null;
            String phone = txtCustomerPhone.getText() != null ? txtCustomerPhone.getText().trim() : "";
            String custName = txtCustomerName.getText() != null ? txtCustomerName.getText().trim() : "";
            if (!phone.isEmpty()) {
                customer = customerRepository.findByPhone(phone).orElseGet(() -> {
                    Customer c = new Customer();
                    c.setId("cust_" + System.currentTimeMillis());
                    c.setName(!custName.isEmpty() ? custName : "Patient " + phone);
                    c.setPhone(phone);
                    c.setCreatedAt(java.time.LocalDateTime.now());
                    return customerRepository.save(c);
                });
            }

            PosBillingService.SaleRequestDto request = new PosBillingService.SaleRequestDto();
            request.financialYearId = userSession.getActiveFinancialYear() != null ? userSession.getActiveFinancialYear().getId() : null;
            request.customerId = customer != null ? customer.getId() : null;
            request.newCustomerName = custName;
            request.newCustomerPhone = phone;
            request.newDoctorName = docName;
            request.newDoctorRegNo = docRegNo;
            request.paymentMode = paymentMethod;

            BigDecimal subtotal = BigDecimal.ZERO;
            BigDecimal cgstTotal = BigDecimal.ZERO;
            BigDecimal sgstTotal = BigDecimal.ZERO;

            for (CartLineModel line : cartLines) {
                request.items.add(new PosBillingService.CartItemDto(
                    line.batch.getId(),
                    line.getQuantity(),
                    line.getRate(),
                    line.batch.getPurchasePrice() != null ? line.batch.getPurchasePrice() : BigDecimal.ZERO
                ));
                subtotal = subtotal.add(line.taxableAmount);
                cgstTotal = cgstTotal.add(line.cgst);
                sgstTotal = sgstTotal.add(line.sgst);
            }

            BigDecimal rawTotal = subtotal.add(cgstTotal).add(sgstTotal);
            BigDecimal roundedTotal = rawTotal.setScale(0, RoundingMode.HALF_UP);
            BigDecimal roundOff = roundedTotal.subtract(rawTotal);

            request.totalAmount = roundedTotal;
            request.totalTax = cgstTotal.add(sgstTotal);
            request.roundOff = roundOff;

            String actorId = userSession.getCurrentUser() != null ? userSession.getCurrentUser().getId() : "user_admin";
            String actorName = userSession.getUserDisplayName();
            String actorRole = userSession.getUserRole();

            PosBillingService.SaleResponseDto response;
            if (isCounterSaleMode) {
                response = posBillingService.processCounterSale(request, actorId, actorName, actorRole);
            } else {
                response = posBillingService.processSale(request, actorId, actorName, actorRole);
            }

            if (response.success) {
                if (!isCounterSaleMode) {
                    Optional<Sale> saleOpt = saleRepository.findById(response.saleId);
                    saleOpt.ifPresent(thermalPrinter::printReceipt);
                }

                String docType = isCounterSaleMode ? "Counter Sale Receipt " : "Invoice ";
                lblBillStatus.setText(docType + response.invoiceNumber + " completed! [₹ " + response.grandTotal + "]");
                lblBillStatus.setStyle("-fx-text-fill: #10B981; -fx-font-weight: bold;");

                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle(isCounterSaleMode ? "Counter Sale Completed" : "Sale Completed Successfully");
                alert.setHeaderText((isCounterSaleMode ? "Receipt: " : "Invoice: ") + response.invoiceNumber);
                alert.setContentText("Total Amount: ₹ " + response.grandTotal +
                    "\nPayment Mode: " + paymentMethod +
                    "\nType: " + (isCounterSaleMode ? "Counter Sale (OTC - saved in counter_sales)" : "Regular Tax Invoice (saved in sale)") +
                    "\nStatus: Stock deducted atomically & receipt logged.");
                alert.showAndWait();

                handleClearBill();
            } else {
                showAlert("Billing Failed", response.message);
            }

        } catch (Exception e) {
            log.error("Failed to complete sale transaction", e);
            showAlert("Billing Error", e.getMessage());
        }
    }

    @FXML
    public void handleClearBill() {
        cartLines.clear();
        stagedSearchItem = null;
        if (txtQuantity != null) {
            txtQuantity.setText("1");
        }
        txtDoctorName.clear();
        txtDoctorRegNo.clear();
        txtCustomerPhone.clear();
        txtCustomerName.clear();
        txtSearchProduct.clear();
        searchResults.clear();
        tblSearchResults.setVisible(false);
        recalculateTotals();
        lblBillStatus.setText("Ready for next customer");
        Platform.runLater(() -> txtSearchProduct.requestFocus());
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    public static class SearchResultModel {
        public final Product product;
        public final Batch batch;
        public final String productName;
        public final String dosageForm;
        public final String batchNumber;
        public final String expiryFormatted;
        public final int currentStock;
        public final BigDecimal mrp;
        public final String rackLocation;
        public final String displayName;

        public SearchResultModel(Product product, Batch batch, String displayName, String dosageForm,
                                 String batchNumber, String expiryFormatted, int currentStock,
                                 BigDecimal mrp, String rackLocation) {
            this.product = product;
            this.batch = batch;
            this.displayName = displayName;
            this.productName = displayName;
            this.dosageForm = dosageForm;
            this.batchNumber = batchNumber;
            this.expiryFormatted = expiryFormatted;
            this.currentStock = currentStock;
            this.mrp = mrp;
            this.rackLocation = rackLocation;
        }

        public String getProductName() { return productName; }
        public String getDosageForm() { return dosageForm; }
        public String getBatchNumber() { return batchNumber; }
        public String getExpiryFormatted() { return expiryFormatted; }
        public int getCurrentStock() { return currentStock; }
        public BigDecimal getMrp() { return mrp; }
        public String getRackLocation() { return rackLocation; }
    }

    public static class CartLineModel {
        public final Product product;
        public final Batch batch;
        public final String displayName;
        public final String batchNumber;
        public final String expiryFormatted;
        public final int availableStock;
        private int quantity;
        public final BigDecimal mrp;
        private BigDecimal discountPercent;
        public final BigDecimal gstRate;

        public BigDecimal taxableAmount = BigDecimal.ZERO;
        public BigDecimal cgst = BigDecimal.ZERO;
        public BigDecimal sgst = BigDecimal.ZERO;
        public BigDecimal totalAmount = BigDecimal.ZERO;

        public CartLineModel(Product product, Batch batch, String displayName, String batchNumber,
                             String expiryFormatted, int availableStock, int quantity,
                             BigDecimal mrp, BigDecimal discountPercent, BigDecimal gstRate) {
            this.product = product;
            this.batch = batch;
            this.displayName = displayName;
            this.batchNumber = batchNumber;
            this.expiryFormatted = expiryFormatted;
            this.availableStock = availableStock;
            this.quantity = quantity;
            this.mrp = mrp != null ? mrp : BigDecimal.ZERO;
            this.discountPercent = discountPercent != null ? discountPercent : BigDecimal.ZERO;
            this.gstRate = gstRate != null ? gstRate : BigDecimal.ZERO;
            recalculate();
        }

        public void recalculate() {
            BigDecimal qty = BigDecimal.valueOf(quantity);
            BigDecimal gross = mrp.multiply(qty);
            BigDecimal disc = gross.multiply(discountPercent).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            this.taxableAmount = gross.subtract(disc);

            BigDecimal hundred = BigDecimal.valueOf(100);
            BigDecimal totalTax = taxableAmount.multiply(gstRate).divide(hundred, 2, RoundingMode.HALF_UP);
            this.cgst = totalTax.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
            this.sgst = totalTax.subtract(this.cgst);
            this.totalAmount = taxableAmount.add(totalTax);
        }

        public String getDisplayName() { return displayName; }
        public String getBatchNumber() { return batchNumber; }
        public String getExpiryFormatted() { return expiryFormatted; }
        public int getAvailableStock() { return availableStock; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int q) { this.quantity = q; recalculate(); }
        public BigDecimal getMrp() { return mrp; }
        public BigDecimal getRate() {
            return quantity > 0 ? taxableAmount.divide(BigDecimal.valueOf(quantity), 2, RoundingMode.HALF_UP) : mrp;
        }
        public BigDecimal getDiscountPercent() { return discountPercent; }
        public void setDiscountPercent(BigDecimal discountPercent) {
            this.discountPercent = discountPercent != null ? discountPercent : BigDecimal.ZERO;
            recalculate();
        }
        public BigDecimal getGstRate() { return gstRate; }
        public BigDecimal getTotalAmount() { return totalAmount; }
    }
}
