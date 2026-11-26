package com.matrixai.controller;

import com.matrixai.security.UserSession;
import com.matrixai.service.DatabaseHealthCheckService;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class MainShellController {

    private static final Logger log = LoggerFactory.getLogger(MainShellController.class);

    @FXML private HBox topHeaderBar;
    @FXML private VBox sidebarContainer;

    @FXML private Label lblPharmacyName;
    @FXML private Label lblLicenses;
    @FXML private Label lblActiveFY;
    @FXML private Label lblUserStaff;
    @FXML private Label lblDbStatus;
    @FXML private Label lblClock;
    @FXML private StackPane contentArea;

    @FXML private Button navDashboard;
    @FXML private Button navPosBilling;
    @FXML private Button navCounterSale;
    @FXML private Button navInventory;
    @FXML private Button navPurchases;
    @FXML private Button navSalesReturns;
    @FXML private Button navHistory;
    @FXML private Button navMastery;
    @FXML private Button navReports;
    @FXML private Button navAccounting;
    @FXML private Button navGstCompliance;
    @FXML private Button navScheduleH1;
    @FXML private Button navSettings;
    @FXML private Button navBackup;
    @FXML private Button btnLockSession;

    @FXML private Button navAccountsParent;
    @FXML private Label lblAccountsArrow;
    @FXML private VBox vboxAccountsSubmenu;

    private List<Button> allNavButtons;

    private final ApplicationContext springContext;
    private final UserSession userSession;
    private final DatabaseHealthCheckService healthCheckService;

    private final Map<String, Node> viewCache = new HashMap<>();

    public MainShellController(ApplicationContext springContext,
                               UserSession userSession,
                               DatabaseHealthCheckService healthCheckService) {
        this.springContext = springContext;
        this.userSession = userSession;
        this.healthCheckService = healthCheckService;
    }

    @FXML
    public void initialize() {
        allNavButtons = Arrays.asList(
            navDashboard, navPosBilling, navCounterSale, navInventory,
            navPurchases, navSalesReturns, navHistory, navMastery, navReports,
            navAccounting, navGstCompliance, navScheduleH1, navSettings, navBackup
        );

        initClock();

        // MANDATORY AUTHENTICATION ENFORCEMENT:
        // Lock the shell on startup. Do not load any internal modules until login succeeds.
        setAuthenticatedShellState(false);
        showLogin();
    }

    private void initClock() {
        if (lblClock != null) {
            DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("hh:mm:ss a");
            lblClock.setText(LocalTime.now().format(timeFormat));
            Timeline clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
                lblClock.setText(LocalTime.now().format(timeFormat));
            }));
            clockTimeline.setCycleCount(Animation.INDEFINITE);
            clockTimeline.play();
        }
    }

    public void setAuthenticatedShellState(boolean authenticated) {
        if (sidebarContainer != null) {
            sidebarContainer.setVisible(authenticated);
            sidebarContainer.setManaged(authenticated);
        }
        if (topHeaderBar != null) {
            topHeaderBar.setVisible(authenticated);
            topHeaderBar.setManaged(authenticated);
        }

        if (authenticated) {
            refreshHeaderStatus();
            applyRolePermissions();
        }
    }

    public void applyRolePermissions() {
        boolean isAdmin = userSession.isAdmin();

        // Purchases Inward: Admin only
        if (navPurchases != null) {
            navPurchases.setVisible(isAdmin);
            navPurchases.setManaged(isAdmin);
        }

        // Reports: Admin only (CRITICAL ACCESS RESTRICTION)
        if (navReports != null) {
            navReports.setVisible(isAdmin);
            navReports.setManaged(isAdmin);
        }

        // Entire Statutory & Accounts Section: Admin only
        if (navAccountsParent != null) {
            navAccountsParent.setVisible(isAdmin);
            navAccountsParent.setManaged(isAdmin);
        }
        if (vboxAccountsSubmenu != null) {
            vboxAccountsSubmenu.setVisible(isAdmin && vboxAccountsSubmenu.isVisible());
            vboxAccountsSubmenu.setManaged(isAdmin && vboxAccountsSubmenu.isManaged());
        }
        if (navSettings != null) {
            navSettings.setVisible(isAdmin);
            navSettings.setManaged(isAdmin);
        }
        if (navBackup != null) {
            navBackup.setVisible(isAdmin);
            navBackup.setManaged(isAdmin);
        }
    }

    public void onLoginSuccess() {
        setAuthenticatedShellState(true);

        if (userSession.isAdmin()) {
            showDashboard();
        } else {
            showPosBilling();
        }
    }

    public void refreshHeaderStatus() {
        if (lblUserStaff != null) {
            String name = userSession.getUserDisplayName();
            String role = userSession.getUserRole();
            lblUserStaff.setText("Pharmacist: " + name + " (" + role + ")");
            if (userSession.isAdmin()) {
                lblUserStaff.setStyle("-fx-background-color: #FEF3C7; -fx-text-fill: #B45309; -fx-border-color: #FDE68A;");
            } else {
                lblUserStaff.setStyle("-fx-background-color: #E0E7FF; -fx-text-fill: #3730A3; -fx-border-color: #C7D2FE;");
            }
        }
        if (lblActiveFY != null) {
            String fyName = (userSession.getActiveFinancialYear() != null)
                ? userSession.getActiveFinancialYear().getName() : "2026-27";
            lblActiveFY.setText("FY " + fyName + " Active");
        }
        if (lblDbStatus != null) {
            boolean dbOk = healthCheckService.isDatabaseHealthy();
            lblDbStatus.setText(dbOk ? "● ONLINE" : "● OFFLINE");
            lblDbStatus.setStyle(dbOk 
                ? "-fx-background-color: #ECFDF5; -fx-text-fill: #16A36A; -fx-font-weight: bold; -fx-padding: 4 10; -fx-background-radius: 20; -fx-border-color: #A7F3D0; -fx-border-width: 1; -fx-border-radius: 20;" 
                : "-fx-background-color: #FEF2F2; -fx-text-fill: #EF4444; -fx-font-weight: bold; -fx-padding: 4 10; -fx-background-radius: 20; -fx-border-color: #FECACA; -fx-border-width: 1; -fx-border-radius: 20;");
        }
    }

    private void setActiveNav(Button targetButton) {
        if (allNavButtons != null) {
            for (Button b : allNavButtons) {
                if (b != null) {
                    b.getStyleClass().remove("nav-button-active");
                }
            }
        }
        if (targetButton != null && !targetButton.getStyleClass().contains("nav-button-active")) {
            targetButton.getStyleClass().add("nav-button-active");
        }
    }

    public void loadView(String fxmlPath) {
        // Enforce authentication before loading ANY non-login view
        if (!"/views/LoginView.fxml".equals(fxmlPath)) {
            if (!userSession.isAuthenticated()) {
                log.warn("Blocked unauthenticated attempt to load view '{}'", fxmlPath);
                showLogin();
                return;
            }

            // Role-based view guards for STAFF
            if (userSession.isStaff()) {
                if (fxmlPath.contains("PurchaseView") ||
                    fxmlPath.contains("AccountingView") ||
                    fxmlPath.contains("GstReportsView") ||
                    fxmlPath.contains("ReportsView") ||
                    fxmlPath.contains("SettingsView")) {
                    log.warn("Security Alert: Staff user '{}' denied access to restricted view '{}'",
                            userSession.getUserDisplayName(), fxmlPath);
                    showError("Access Denied", "Your Staff role does not have authorization to view this module.\nAdministrator privileges are required.");
                    return;
                }
            }
        }

        try {
            Node node = viewCache.get(fxmlPath);
            if (node == null) {
                URL resource = getClass().getResource(fxmlPath);
                if (resource == null) {
                    showError("View Not Found", "Could not locate view resource: " + fxmlPath);
                    return;
                }
                FXMLLoader loader = new FXMLLoader(resource);
                loader.setControllerFactory(springContext::getBean);
                node = loader.load();
                viewCache.put(fxmlPath, node);
            }
            contentArea.getChildren().setAll(node);
        } catch (Exception e) {
            log.error("Failed to load FXML view: {}", fxmlPath, e);
            Throwable root = e;
            while (root.getCause() != null) {
                root = root.getCause();
            }
            showError("UI Navigation Error", "Could not load view: " + root.getMessage());
        }
    }

    public void showLogin() {
        setActiveNav(null);
        loadView("/views/LoginView.fxml");
    }

    @FXML public void showDashboard() { setActiveNav(navDashboard); loadView("/views/DashboardView.fxml"); }
    @FXML public void showPosBilling() {
        setActiveNav(navPosBilling);
        loadView("/views/PosBillingView.fxml");
        try {
            PosBillingController posCtrl = springContext.getBean(PosBillingController.class);
            posCtrl.setCounterSaleMode(false);
        } catch (Exception ignored) {}
    }

    @FXML public void showCounterSale() {
        setActiveNav(navCounterSale);
        loadView("/views/PosBillingView.fxml");
        try {
            PosBillingController posCtrl = springContext.getBean(PosBillingController.class);
            posCtrl.setCounterSaleMode(true);
        } catch (Exception ignored) {}
    }

    @FXML public void showInventory() { setActiveNav(navInventory); loadView("/views/InventoryView.fxml"); }
    
    @FXML public void showPurchase() { 
        if (!userSession.isAdmin()) {
            showError("Access Denied", "Purchase Inward and invoice details are restricted to Administrators.");
            return;
        }
        setActiveNav(navPurchases); 
        loadView("/views/PurchaseView.fxml"); 
    }
    
    @FXML public void showPurchases() { showPurchase(); }
    @FXML public void showSalesReturn() { setActiveNav(navSalesReturns); loadView("/views/SalesReturnView.fxml"); }
    @FXML public void showSalesReturns() { showSalesReturn(); }
    @FXML public void showHistory() { setActiveNav(navHistory); loadView("/views/SalesReturnView.fxml"); }

    @FXML public void showMastery() {
        setActiveNav(navMastery);
        loadView("/views/MasteryView.fxml");
    }

    @FXML public void showReports() {
        if (!userSession.isAdmin()) {
            showError("Access Denied", "The Reports module is strictly restricted to Administrators.");
            return;
        }
        setActiveNav(navReports);
        loadView("/views/ReportsView.fxml");
    }

    @FXML
    public void toggleAccountsMenu() {
        if (!userSession.isAdmin()) {
            showError("Access Denied", "The Statutory & Accounts module is restricted to Administrators.");
            return;
        }
        if (vboxAccountsSubmenu != null) {
            boolean isExpanded = vboxAccountsSubmenu.isVisible();
            setAccountsMenuExpanded(!isExpanded);
            if (!isExpanded) {
                showAccounting();
            }
        }
    }

    public void setAccountsMenuExpanded(boolean expand) {
        if (vboxAccountsSubmenu != null) {
            vboxAccountsSubmenu.setVisible(expand);
            vboxAccountsSubmenu.setManaged(expand);
        }
        if (lblAccountsArrow != null) {
            lblAccountsArrow.setText(expand ? "▼" : "▶");
        }
        if (navAccountsParent != null) {
            if (expand) {
                if (!navAccountsParent.getStyleClass().contains("nav-parent-open")) {
                    navAccountsParent.getStyleClass().add("nav-parent-open");
                }
            } else {
                navAccountsParent.getStyleClass().remove("nav-parent-open");
            }
        }
    }

    @FXML public void showScheduleH1() { setActiveNav(navScheduleH1); loadView("/views/ScheduleH1View.fxml"); }
    
    @FXML public void showGstCompliance() { 
        if (!userSession.isAdmin()) {
            showError("Access Denied", "Statutory GST reports and tax reconciliation are restricted to Administrators.");
            return;
        }
        setAccountsMenuExpanded(true); 
        setActiveNav(navGstCompliance); 
        loadView("/views/GstReportsView.fxml"); 
    }
    
    @FXML public void showAccounting() { 
        if (!userSession.isAdmin()) {
            showError("Access Denied", "General Ledger and accounting statements are restricted to Administrators.");
            return;
        }
        setAccountsMenuExpanded(true); 
        setActiveNav(navAccounting); 
        loadView("/views/AccountingView.fxml"); 
    }
    
    @FXML public void showSettings() { 
        if (!userSession.isAdmin()) {
            showError("Access Denied", "System settings and staff management are restricted to Administrators.");
            return;
        }
        setAccountsMenuExpanded(true); 
        setActiveNav(navSettings); 
        loadView("/views/SettingsView.fxml"); 
    }
    
    @FXML public void showBackupRestore() { 
        if (!userSession.isAdmin()) {
            showError("Access Denied", "Database backup and disaster recovery are restricted to Administrators.");
            return;
        }
        setAccountsMenuExpanded(true); 
        setActiveNav(navBackup); 
        loadView("/views/SettingsView.fxml"); 
    }

    @FXML
    public void handleLockSession() {
        handleLogout();
    }

    @FXML
    public void handleLogout() {
        userSession.clearSession();
        setAuthenticatedShellState(false);
        showLogin();
    }

    public void handleGlobalKeyShortcut(KeyEvent event) {
        if (!userSession.isAuthenticated()) {
            // Absolutely no shortcuts allowed while unauthenticated
            event.consume();
            return;
        }

        KeyCode code = event.getCode();

        // Lock / Esc is always allowed for quick logout
        if (code == KeyCode.ESCAPE) {
            handleLogout();
            event.consume();
            return;
        }

        // Enforce staff restrictions on shortcuts
        if (userSession.isStaff()) {
            if (code == KeyCode.F5 || code == KeyCode.F8 || code == KeyCode.F9 || code == KeyCode.F11 || code == KeyCode.F12) {
                log.warn("Blocked Staff shortcut attempt: {}", code);
                showError("Access Denied", "This shortcut is restricted to Administrator accounts.");
                event.consume();
                return;
            }
        }

        if (code == KeyCode.F1) {
            showDashboard();
            event.consume();
        } else if (code == KeyCode.F2) {
            showPosBilling();
            event.consume();
        } else if (code == KeyCode.F3) {
            showCounterSale();
            event.consume();
        } else if (code == KeyCode.F4) {
            showInventory();
            event.consume();
        } else if (code == KeyCode.F5) {
            showPurchase();
            event.consume();
        } else if (code == KeyCode.F6) {
            showSalesReturn();
            event.consume();
        } else if (code == KeyCode.F7) {
            showHistory();
            event.consume();
        } else if (code == KeyCode.F8) {
            showAccounting();
            event.consume();
        } else if (code == KeyCode.F9) {
            showGstCompliance();
            event.consume();
        } else if (code == KeyCode.F10) {
            showScheduleH1();
            event.consume();
        } else if (code == KeyCode.F11) {
            showSettings();
            event.consume();
        } else if (code == KeyCode.F12) {
            showBackupRestore();
            event.consume();
        }
    }

    private void showError(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
