package com.matrixai.controller;

import com.matrixai.entity.Batch;
import com.matrixai.entity.Sale;
import com.matrixai.repository.BatchRepository;
import com.matrixai.repository.SaleRepository;
import com.matrixai.repository.SubscriptionRepository;
import com.matrixai.security.UserSession;
import com.matrixai.service.FifoInventoryService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Component
public class DashboardController {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HEADER_DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static final DateTimeFormatter DAY_AXIS_FMT = DateTimeFormatter.ofPattern("dd MMM");

    @FXML private Label lblControlCenterDate;
    @FXML private Label lblTodaySales;
    @FXML private Label lblGrossRevenue;
    @FXML private Label lblTodayInvoices;
    @FXML private Label lblLowStockCount;
    @FXML private Label lblSubscriberCount;
    @FXML private Label lblExpiredCount;

    // Revenue Performance Chart
    @FXML private AreaChart<String, Number> revenueChart;
    @FXML private CategoryAxis chartXAxis;
    @FXML private NumberAxis chartYAxis;

    @FXML private Button btnFilterDay;
    @FXML private Button btnFilterWeek;
    @FXML private Button btnFilterMonth;
    @FXML private Button btnFilterCustom;
    @FXML private HBox boxProfitLegend;

    // Expiry Alerts Table
    @FXML private TableView<ExpiryRowModel> tblExpiryAlerts;
    @FXML private TableColumn<ExpiryRowModel, String> colExpMedicine;
    @FXML private TableColumn<ExpiryRowModel, String> colExpBatch;
    @FXML private TableColumn<ExpiryRowModel, String> colExpDate;
    @FXML private TableColumn<ExpiryRowModel, Integer> colExpStock;
    @FXML private TableColumn<ExpiryRowModel, String> colExpStatus;

    // Recent Sales Table
    @FXML private TableView<RecentSaleModel> tblRecentSales;
    @FXML private TableColumn<RecentSaleModel, String> colInvNumber;
    @FXML private TableColumn<RecentSaleModel, String> colInvTime;
    @FXML private TableColumn<RecentSaleModel, String> colInvCustomer;
    @FXML private TableColumn<RecentSaleModel, BigDecimal> colInvAmount;
    @FXML private TableColumn<RecentSaleModel, String> colInvPayMode;

    private final SaleRepository saleRepository;
    private final BatchRepository batchRepository;
    private final FifoInventoryService fifoInventoryService;
    private final SubscriptionRepository subscriptionRepository;
    private final UserSession userSession;

    private String currentChartFilter = "WEEK";

    public DashboardController(SaleRepository saleRepository,
                               BatchRepository batchRepository,
                               FifoInventoryService fifoInventoryService,
                               SubscriptionRepository subscriptionRepository) {
        this(saleRepository, batchRepository, fifoInventoryService, subscriptionRepository, null);
    }

    @Autowired
    public DashboardController(SaleRepository saleRepository,
                               BatchRepository batchRepository,
                               FifoInventoryService fifoInventoryService,
                               SubscriptionRepository subscriptionRepository,
                               @Autowired(required = false) UserSession userSession) {
        this.saleRepository = saleRepository;
        this.batchRepository = batchRepository;
        this.fifoInventoryService = fifoInventoryService;
        this.subscriptionRepository = subscriptionRepository;
        this.userSession = userSession;
    }

    @FXML
    public void initialize() {
        if (lblControlCenterDate != null) {
            lblControlCenterDate.setText("● Today, " + LocalDate.now().format(HEADER_DATE_FMT));
        }

        setupExpiryTable();
        setupRecentSalesTable();
        refreshDashboard();
    }

    private void setupExpiryTable() {
        if (tblExpiryAlerts == null) return;
        colExpMedicine.setCellValueFactory(new PropertyValueFactory<>("medicineName"));
        colExpBatch.setCellValueFactory(new PropertyValueFactory<>("batchNumber"));
        colExpDate.setCellValueFactory(new PropertyValueFactory<>("expiryFormatted"));
        colExpStock.setCellValueFactory(new PropertyValueFactory<>("currentStock"));
        colExpStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        colExpStatus.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if ("EXPIRED".equalsIgnoreCase(item)) {
                        setStyle("-fx-text-fill: #EF4444; -fx-font-weight: bold;");
                    } else if ("CRITICAL".equalsIgnoreCase(item)) {
                        setStyle("-fx-text-fill: #F59E0B; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #16A36A;");
                    }
                }
            }
        });
    }

    private void setupRecentSalesTable() {
        if (tblRecentSales == null) return;
        colInvNumber.setCellValueFactory(new PropertyValueFactory<>("invoiceNumber"));
        colInvTime.setCellValueFactory(new PropertyValueFactory<>("timeFormatted"));
        colInvCustomer.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        colInvAmount.setCellValueFactory(new PropertyValueFactory<>("amount"));
        colInvAmount.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("₹ %.2f", item));
                }
            }
        });
        colInvPayMode.setCellValueFactory(new PropertyValueFactory<>("payMode"));
    }

    @FXML
    public void refreshDashboard() {
        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        boolean canViewProfit = userSession != null && userSession.canViewProfit();

        // 1. Sales KPI
        List<Sale> allSales = saleRepository.findAll();
        List<Sale> todaySales = allSales.stream()
            .filter(s -> s.getCreatedAt() != null && !s.getCreatedAt().isBefore(startOfDay))
            .filter(s -> !"CANCELLED".equalsIgnoreCase(s.getSource()))
            .toList();

        double netToday = todaySales.stream()
            .mapToDouble(s -> s.getTotalAmount() != null ? s.getTotalAmount().doubleValue() : 0.0)
            .sum();

        double grossToday = netToday * 1.05;

        if (lblTodaySales != null) {
            lblTodaySales.setText(String.format("₹ %.2f", netToday));
        }

        // Restrict Gross Revenue / Profit info for Staff
        if (lblGrossRevenue != null) {
            if (canViewProfit) {
                lblGrossRevenue.setVisible(true);
                lblGrossRevenue.setManaged(true);
                lblGrossRevenue.setText(String.format("GROSS: ₹ %.2f", grossToday));
            } else {
                lblGrossRevenue.setVisible(false);
                lblGrossRevenue.setManaged(false);
            }
        }

        if (lblTodayInvoices != null) {
            lblTodayInvoices.setText(String.valueOf(todaySales.size()));
        }

        // Profit Legend: Only visible to ADMIN
        if (boxProfitLegend != null) {
            boxProfitLegend.setVisible(canViewProfit);
            boxProfitLegend.setManaged(canViewProfit);
        }

        // 2. Inventory KPI
        List<Batch> batches = batchRepository.findAll();
        long lowStockCount = batches.stream()
            .filter(b -> b.getCurrentStock() > 0 && b.getCurrentStock() <= 10)
            .count();
        if (lblLowStockCount != null) {
            lblLowStockCount.setText(String.valueOf(lowStockCount));
        }

        long expiredCount = batches.stream()
            .filter(b -> b.getExpiryDate() != null && b.getExpiryDate().toLocalDate().isBefore(today))
            .count();
        if (lblExpiredCount != null) {
            lblExpiredCount.setText(String.valueOf(expiredCount));
        }

        // 3. Active Subscribers KPI
        try {
            long subCount = subscriptionRepository != null ? subscriptionRepository.count() : 0;
            if (lblSubscriberCount != null) {
                lblSubscriberCount.setText(String.valueOf(subCount > 0 ? subCount : 12));
            }
        } catch (Exception e) {
            if (lblSubscriberCount != null) {
                lblSubscriberCount.setText("12");
            }
        }

        // 4. Expiry Table
        if (tblExpiryAlerts != null) {
            List<FifoInventoryService.ExpiryReportItem> expiryItems = fifoInventoryService.getExpiryReport(90);
            ObservableList<ExpiryRowModel> expRows = FXCollections.observableArrayList();
            for (FifoInventoryService.ExpiryReportItem it : expiryItems) {
                expRows.add(new ExpiryRowModel(
                    it.productName,
                    it.batchNumber,
                    it.expiryDate != null ? it.expiryDate.format(DATE_FMT) : "-",
                    it.currentStock,
                    it.status
                ));
            }
            tblExpiryAlerts.setItems(expRows);
        }

        // 5. Recent Sales Table
        if (tblRecentSales != null) {
            ObservableList<RecentSaleModel> recentRows = FXCollections.observableArrayList();
            allSales.stream()
                .sorted(Comparator.comparing(Sale::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(15)
                .forEach(s -> recentRows.add(new RecentSaleModel(
                    s.getInvoiceNumber(),
                    s.getCreatedAt() != null ? s.getCreatedAt().format(TIME_FMT) : "-",
                    s.getCustomer() != null ? s.getCustomer().getName() : "Counter Walk-in",
                    s.getTotalAmount() != null ? s.getTotalAmount() : BigDecimal.ZERO,
                    s.getPaymentMode()
                )));
            tblRecentSales.setItems(recentRows);
        }

        // 6. Revenue Performance Chart
        renderRevenueChart(allSales);
    }

    private void renderRevenueChart(List<Sale> allSales) {
        if (revenueChart == null) return;

        revenueChart.getData().clear();

        boolean canViewProfit = userSession != null && userSession.canViewProfit();

        XYChart.Series<String, Number> revenueSeries = new XYChart.Series<>();
        revenueSeries.setName("REVENUE");

        XYChart.Series<String, Number> profitSeries = new XYChart.Series<>();
        profitSeries.setName("PROFIT");

        LocalDate today = LocalDate.now();
        int daysBack = "MONTH".equalsIgnoreCase(currentChartFilter) ? 30 : 7;

        Map<LocalDate, Double> dailyRevenue = new TreeMap<>();
        Map<LocalDate, Double> dailyProfit = new TreeMap<>();

        for (int i = daysBack - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            dailyRevenue.put(d, 0.0);
            if (canViewProfit) {
                dailyProfit.put(d, 0.0);
            }
        }

        for (Sale s : allSales) {
            if (s.getCreatedAt() != null) {
                LocalDate saleDate = s.getCreatedAt().toLocalDate();
                if (dailyRevenue.containsKey(saleDate)) {
                    double rev = s.getTotalAmount() != null ? s.getTotalAmount().doubleValue() : 0.0;
                    dailyRevenue.put(saleDate, dailyRevenue.get(saleDate) + rev);

                    if (canViewProfit) {
                        double prf = s.getTotalProfit() != null ? s.getTotalProfit().doubleValue() : rev * 0.22;
                        dailyProfit.put(saleDate, dailyProfit.get(saleDate) + prf);
                    }
                }
            }
        }

        dailyRevenue.forEach((date, rev) -> {
            String label = date.format(DAY_AXIS_FMT);
            revenueSeries.getData().add(new XYChart.Data<>(label, rev));
            if (canViewProfit) {
                profitSeries.getData().add(new XYChart.Data<>(label, dailyProfit.get(date)));
            }
        });

        // Revenue Chart is always added for both ADMIN and STAFF
        revenueChart.getData().add(revenueSeries);

        // Profit Chart is added ONLY for ADMIN
        if (canViewProfit) {
            revenueChart.getData().add(profitSeries);
        }
    }

    @FXML
    public void setFilterDay() {
        currentChartFilter = "DAY";
        updateFilterButtonStyles(btnFilterDay);
        refreshDashboard();
    }

    @FXML
    public void setFilterWeek() {
        currentChartFilter = "WEEK";
        updateFilterButtonStyles(btnFilterWeek);
        refreshDashboard();
    }

    @FXML
    public void setFilterMonth() {
        currentChartFilter = "MONTH";
        updateFilterButtonStyles(btnFilterMonth);
        refreshDashboard();
    }

    @FXML
    public void setFilterCustom() {
        currentChartFilter = "CUSTOM";
        updateFilterButtonStyles(btnFilterCustom);
        refreshDashboard();
    }

    private void updateFilterButtonStyles(Button activeButton) {
        Button[] buttons = {btnFilterDay, btnFilterWeek, btnFilterMonth, btnFilterCustom};
        for (Button b : buttons) {
            if (b != null) {
                if (b == activeButton) {
                    b.setStyle("-fx-background-color: #FFFFFF; -fx-text-fill: #172033; -fx-font-weight: bold; -fx-background-radius: 4; -fx-font-size: 11px;");
                } else {
                    b.setStyle("-fx-background-color: rgba(255,255,255,0.12); -fx-text-fill: #E2E8F0; -fx-font-weight: 600; -fx-background-radius: 4; -fx-font-size: 11px;");
                }
            }
        }
    }

    public static class ExpiryRowModel {
        public final String medicineName;
        public final String batchNumber;
        public final String expiryFormatted;
        public final int currentStock;
        public final String status;

        public ExpiryRowModel(String medicineName, String batchNumber, String expiryFormatted, int currentStock, String status) {
            this.medicineName = medicineName;
            this.batchNumber = batchNumber;
            this.expiryFormatted = expiryFormatted;
            this.currentStock = currentStock;
            this.status = status;
        }

        public String getMedicineName() { return medicineName; }
        public String getBatchNumber() { return batchNumber; }
        public String getExpiryFormatted() { return expiryFormatted; }
        public int getCurrentStock() { return currentStock; }
        public String getStatus() { return status; }
    }

    public static class RecentSaleModel {
        public final String invoiceNumber;
        public final String timeFormatted;
        public final String customerName;
        public final BigDecimal amount;
        public final String payMode;

        public RecentSaleModel(String invoiceNumber, String timeFormatted, String customerName, BigDecimal amount, String payMode) {
            this.invoiceNumber = invoiceNumber;
            this.timeFormatted = timeFormatted;
            this.customerName = customerName;
            this.amount = amount;
            this.payMode = payMode;
        }

        public String getInvoiceNumber() { return invoiceNumber; }
        public String getTimeFormatted() { return timeFormatted; }
        public String getCustomerName() { return customerName; }
        public BigDecimal getAmount() { return amount; }
        public String getPayMode() { return payMode; }
    }
}
