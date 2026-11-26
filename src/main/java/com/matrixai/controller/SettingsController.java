package com.matrixai.controller;

import com.matrixai.entity.BusinessSettings;
import com.matrixai.entity.FinancialYear;
import com.matrixai.entity.User;
import com.matrixai.repository.BusinessSettingsRepository;
import com.matrixai.repository.UserRepository;
import com.matrixai.security.UserSession;
import com.matrixai.service.AccountingService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class SettingsController {

    private static final Logger log = LoggerFactory.getLogger(SettingsController.class);

    @FXML private TextField txtPharmacyName;
    @FXML private TextField txtDl20b;
    @FXML private TextField txtDl21b;
    @FXML private TextField txtGstin;
    @FXML private TextField txtAddress;
    @FXML private TextField txtPhone;

    @FXML private Label lblActiveFyDetails;

    @FXML private TableView<User> tblUsers;
    @FXML private TableColumn<User, String> colUserName;
    @FXML private TableColumn<User, String> colUserRole;
    @FXML private TableColumn<User, String> colUserStatus;

    private final BusinessSettingsRepository settingsRepository;
    private final UserRepository userRepository;
    private final AccountingService accountingService;
    private final UserSession userSession;

    private final ObservableList<User> userList = FXCollections.observableArrayList();

    public SettingsController(BusinessSettingsRepository settingsRepository,
                              UserRepository userRepository,
                              AccountingService accountingService,
                              UserSession userSession) {
        this.settingsRepository = settingsRepository;
        this.userRepository = userRepository;
        this.accountingService = accountingService;
        this.userSession = userSession;
    }

    @FXML
    public void initialize() {
        if (userSession != null && userSession.isStaff()) {
            throw new SecurityException("ACCESS DENIED: Staff role is not authorized to access system settings or user management.");
        }
        loadSettings();
        setupUserTable();
        loadUsers();
    }

    private void loadSettings() {
        BusinessSettings settings = settingsRepository.findAll().stream().findFirst().orElse(null);
        if (settings != null) {
            txtPharmacyName.setText(settings.getName());
            txtDl20b.setText(settings.getDl20b());
            txtDl21b.setText(settings.getDl21b());
            txtGstin.setText(settings.getGstin());
            txtAddress.setText(settings.getAddress());
            txtPhone.setText(settings.getPhone());
        } else {
            txtPharmacyName.setText("SHREE VELAMMAL PHARMACY");
            txtDl20b.setText("TN-MD-20B-12345");
            txtDl21b.setText("TN-MD-21B-67890");
            txtGstin.setText("33AABCU9603R1ZM");
            txtAddress.setText("14, Sannathi Street, Madurai - 625001");
            txtPhone.setText("0452-2345678");
        }

        FinancialYear fy = userSession.getActiveFinancialYear();
        if (fy != null) {
            lblActiveFyDetails.setText("Active FY: " + fy.getName() + " (" + fy.getStartDateAsLocalDate() + " to " + fy.getEndDateAsLocalDate() + ")");
        }
    }

    private void setupUserTable() {
        colUserName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colUserRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colUserStatus.setCellValueFactory(cellData -> {
            boolean active = cellData.getValue().isActive();
            return new javafx.beans.property.SimpleStringProperty(active ? "ACTIVE" : "INACTIVE");
        });

        tblUsers.setItems(userList);
    }

    private void loadUsers() {
        List<User> users = userRepository.findAll();
        userList.setAll(users);
        if (!userList.isEmpty()) {
            tblUsers.getSelectionModel().select(0);
        }
    }

    @FXML
    public void handleSaveSettings() {
        BusinessSettings settings = settingsRepository.findAll().stream().findFirst().orElseGet(() -> {
            BusinessSettings s = new BusinessSettings();
            s.setId("settings_default");
            return s;
        });

        settings.setName(txtPharmacyName.getText().trim());
        settings.setDl20b(txtDl20b.getText().trim());
        settings.setDl21b(txtDl21b.getText().trim());
        settings.setGstin(txtGstin.getText().trim());
        settings.setAddress(txtAddress.getText().trim());
        settings.setPhone(txtPhone.getText().trim());
        settings.setUpdatedAt(java.time.LocalDateTime.now());

        settingsRepository.save(settings);

        showInfo("Settings Saved", "Pharmacy profile and drug licenses updated successfully.");
    }

    @FXML
    public void handleCloseFinancialYear() {
        FinancialYear fy = userSession.getActiveFinancialYear();
        if (fy == null) {
            showWarning("No Active FY", "No active financial year found.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Financial Year Closing");
        confirm.setHeaderText("Closing " + fy.getName());
        confirm.setContentText("This will verify balanced double-entry accounting records (Trial Balance) and lock the year from modifications.\n\nAre you sure you want to proceed?");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                String userId = (userSession.getCurrentUser() != null) ? userSession.getCurrentUser().getId() : "user_admin";
                boolean closed = accountingService.closeFinancialYear(fy.getId(), userId);
                if (closed) {
                    showInfo("Financial Year Closed", "Financial year " + fy.getName() + " closed successfully.\nBalanced accounting verified.");
                    loadSettings();
                }
            } catch (Exception e) {
                log.error("Failed to close financial year", e);
                showWarning("Year Close Blocked", e.getMessage());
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
