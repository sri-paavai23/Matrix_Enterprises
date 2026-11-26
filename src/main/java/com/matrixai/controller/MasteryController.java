package com.matrixai.controller;

import com.matrixai.entity.*;
import com.matrixai.service.MasteryService;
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

import java.util.Optional;

@Component
public class MasteryController {

    private static final Logger log = LoggerFactory.getLogger(MasteryController.class);

    @FXML private TabPane tabPaneMastery;
    @FXML private Label lblMasteryStatus;

    // 1. Marketers
    @FXML private TextField txtSearchMarketer;
    @FXML private TableView<MarketerMaster> tblMarketers;
    @FXML private TableColumn<MarketerMaster, String> colMktName;
    @FXML private TableColumn<MarketerMaster, String> colMktCode;
    @FXML private TableColumn<MarketerMaster, String> colMktContact;
    @FXML private TableColumn<MarketerMaster, String> colMktPhone;
    @FXML private TableColumn<MarketerMaster, String> colMktEmail;
    @FXML private TableColumn<MarketerMaster, String> colMktAddress;

    // 2. Manufacturers
    @FXML private TextField txtSearchManufacturer;
    @FXML private TableView<ManufacturerMaster> tblManufacturers;
    @FXML private TableColumn<ManufacturerMaster, String> colMfrName;
    @FXML private TableColumn<ManufacturerMaster, String> colMfrCode;
    @FXML private TableColumn<ManufacturerMaster, String> colMfrContact;
    @FXML private TableColumn<ManufacturerMaster, String> colMfrPhone;
    @FXML private TableColumn<ManufacturerMaster, String> colMfrEmail;
    @FXML private TableColumn<ManufacturerMaster, String> colMfrAddress;

    // 3. Product Types
    @FXML private TextField txtSearchProductType;
    @FXML private TableView<ProductTypeMaster> tblProductTypes;
    @FXML private TableColumn<ProductTypeMaster, String> colPtName;
    @FXML private TableColumn<ProductTypeMaster, String> colPtCode;
    @FXML private TableColumn<ProductTypeMaster, String> colPtDesc;

    // 4. Suppliers
    @FXML private TextField txtSearchSupplier;
    @FXML private TableView<Vendor> tblSuppliers;
    @FXML private TableColumn<Vendor, String> colSupName;
    @FXML private TableColumn<Vendor, String> colSupGstin;
    @FXML private TableColumn<Vendor, String> colSupContact;
    @FXML private TableColumn<Vendor, String> colSupPhone;
    @FXML private TableColumn<Vendor, String> colSupEmail;
    @FXML private TableColumn<Vendor, String> colSupAddress;

    // 5. Doctors & Customers
    @FXML private TableView<Doctor> tblDoctors;
    @FXML private TableColumn<Doctor, String> colDocName;
    @FXML private TableColumn<Doctor, String> colDocReg;
    @FXML private TableColumn<Doctor, String> colDocHospital;
    @FXML private TableColumn<Doctor, String> colDocPhone;

    @FXML private TableView<Customer> tblCustomers;
    @FXML private TableColumn<Customer, String> colCustName;
    @FXML private TableColumn<Customer, String> colCustPhone;
    @FXML private TableColumn<Customer, String> colCustGstin;
    @FXML private TableColumn<Customer, String> colCustAddress;

    private final MasteryService masteryService;

    private final ObservableList<MarketerMaster> marketerList = FXCollections.observableArrayList();
    private final ObservableList<ManufacturerMaster> manufacturerList = FXCollections.observableArrayList();
    private final ObservableList<ProductTypeMaster> productTypeList = FXCollections.observableArrayList();
    private final ObservableList<Vendor> supplierList = FXCollections.observableArrayList();
    private final ObservableList<Doctor> doctorList = FXCollections.observableArrayList();
    private final ObservableList<Customer> customerList = FXCollections.observableArrayList();

    public MasteryController(MasteryService masteryService) {
        this.masteryService = masteryService;
    }

    @FXML
    public void initialize() {
        setupMarketerTable();
        setupManufacturerTable();
        setupProductTypeTable();
        setupSupplierTable();
        setupDoctorCustomerTables();

        refreshAll();
    }

    private void setupMarketerTable() {
        colMktName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colMktCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colMktContact.setCellValueFactory(new PropertyValueFactory<>("contactPerson"));
        colMktPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colMktEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colMktAddress.setCellValueFactory(new PropertyValueFactory<>("address"));
        tblMarketers.setItems(marketerList);

        if (txtSearchMarketer != null) {
            txtSearchMarketer.textProperty().addListener((obs, oldVal, newVal) -> filterMarketers(newVal));
        }
    }

    private void setupManufacturerTable() {
        colMfrName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colMfrCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colMfrContact.setCellValueFactory(new PropertyValueFactory<>("contactPerson"));
        colMfrPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colMfrEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colMfrAddress.setCellValueFactory(new PropertyValueFactory<>("address"));
        tblManufacturers.setItems(manufacturerList);

        if (txtSearchManufacturer != null) {
            txtSearchManufacturer.textProperty().addListener((obs, oldVal, newVal) -> filterManufacturers(newVal));
        }
    }

    private void setupProductTypeTable() {
        colPtName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colPtCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colPtDesc.setCellValueFactory(new PropertyValueFactory<>("description"));
        tblProductTypes.setItems(productTypeList);

        if (txtSearchProductType != null) {
            txtSearchProductType.textProperty().addListener((obs, oldVal, newVal) -> filterProductTypes(newVal));
        }
    }

    private void setupSupplierTable() {
        colSupName.setCellValueFactory(new PropertyValueFactory<>("companyName"));
        colSupGstin.setCellValueFactory(new PropertyValueFactory<>("gstin"));
        colSupContact.setCellValueFactory(new PropertyValueFactory<>("contactPerson"));
        colSupPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colSupEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colSupAddress.setCellValueFactory(new PropertyValueFactory<>("address"));
        tblSuppliers.setItems(supplierList);

        if (txtSearchSupplier != null) {
            txtSearchSupplier.textProperty().addListener((obs, oldVal, newVal) -> filterSuppliers(newVal));
        }
    }

    private void setupDoctorCustomerTables() {
        colDocName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colDocReg.setCellValueFactory(new PropertyValueFactory<>("registrationNumber"));
        colDocHospital.setCellValueFactory(new PropertyValueFactory<>("hospital"));
        colDocPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        tblDoctors.setItems(doctorList);

        colCustName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colCustPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colCustGstin.setCellValueFactory(new PropertyValueFactory<>("gstin"));
        colCustAddress.setCellValueFactory(new PropertyValueFactory<>("address"));
        tblCustomers.setItems(customerList);
    }

    public void refreshAll() {
        handleRefreshMarketers();
        handleRefreshManufacturers();
        handleRefreshProductTypes();
        handleRefreshSuppliers();
        refreshDoctorsAndCustomers();
    }

    // ==========================================
    // MARKETER ACTIONS
    // ==========================================
    @FXML
    public void handleRefreshMarketers() {
        marketerList.setAll(masteryService.getAllMarketers());
    }

    private void filterMarketers(String query) {
        if (query == null || query.trim().isEmpty()) {
            handleRefreshMarketers();
            return;
        }
        String q = query.trim().toLowerCase();
        marketerList.setAll(masteryService.getAllMarketers().stream()
            .filter(m -> (m.getName() != null && m.getName().toLowerCase().contains(q)) ||
                         (m.getCode() != null && m.getCode().toLowerCase().contains(q)))
            .toList());
    }

    @FXML
    public void handleAddMarketer() {
        showMarketerDialog(null);
    }

    @FXML
    public void handleEditMarketer() {
        MarketerMaster selected = tblMarketers.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a Marketer from the table to edit.");
            return;
        }
        showMarketerDialog(selected);
    }

    @FXML
    public void handleDeleteMarketer() {
        MarketerMaster selected = tblMarketers.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a Marketer to delete.");
            return;
        }
        if (confirmDelete("Delete Marketer", "Are you sure you want to delete marketer '" + selected.getName() + "'?")) {
            try {
                masteryService.deleteMarketer(selected.getId());
                handleRefreshMarketers();
            } catch (Exception e) {
                showAlert("Delete Error", "Cannot delete marketer: " + e.getMessage());
            }
        }
    }

    private void showMarketerDialog(MarketerMaster existing) {
        Dialog<MarketerMaster> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add Marketer Master" : "Edit Marketer Master");
        dialog.setHeaderText(existing == null ? "Create New Pharmaceutical Marketer" : "Modify Marketer Details");

        ButtonType btnSaveType = new ButtonType(existing == null ? "Create" : "Update", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSaveType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 30, 10, 10));

        TextField txtName = new TextField(existing != null ? existing.getName() : "");
        TextField txtCode = new TextField(existing != null ? existing.getCode() : "");
        TextField txtContact = new TextField(existing != null ? existing.getContactPerson() : "");
        TextField txtPhone = new TextField(existing != null ? existing.getPhone() : "");
        TextField txtEmail = new TextField(existing != null ? existing.getEmail() : "");
        TextField txtAddress = new TextField(existing != null ? existing.getAddress() : "");

        grid.add(new Label("Marketer Name *:"), 0, 0);
        grid.add(txtName, 1, 0);
        grid.add(new Label("Code:"), 0, 1);
        grid.add(txtCode, 1, 1);
        grid.add(new Label("Contact Person:"), 0, 2);
        grid.add(txtContact, 1, 2);
        grid.add(new Label("Phone:"), 0, 3);
        grid.add(txtPhone, 1, 3);
        grid.add(new Label("Email:"), 0, 4);
        grid.add(txtEmail, 1, 4);
        grid.add(new Label("Address:"), 0, 5);
        grid.add(txtAddress, 1, 5);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(b -> {
            if (b == btnSaveType) {
                try {
                    return masteryService.saveMarketer(
                        existing != null ? existing.getId() : null,
                        txtName.getText(),
                        txtCode.getText(),
                        txtContact.getText(),
                        txtPhone.getText(),
                        txtEmail.getText(),
                        txtAddress.getText()
                    );
                } catch (Exception ex) {
                    showAlert("Validation Error", ex.getMessage());
                    return null;
                }
            }
            return null;
        });

        Optional<MarketerMaster> res = dialog.showAndWait();
        res.ifPresent(m -> handleRefreshMarketers());
    }

    // ==========================================
    // MANUFACTURER ACTIONS
    // ==========================================
    @FXML
    public void handleRefreshManufacturers() {
        manufacturerList.setAll(masteryService.getAllManufacturers());
    }

    private void filterManufacturers(String query) {
        if (query == null || query.trim().isEmpty()) {
            handleRefreshManufacturers();
            return;
        }
        String q = query.trim().toLowerCase();
        manufacturerList.setAll(masteryService.getAllManufacturers().stream()
            .filter(m -> (m.getName() != null && m.getName().toLowerCase().contains(q)) ||
                         (m.getCode() != null && m.getCode().toLowerCase().contains(q)))
            .toList());
    }

    @FXML
    public void handleAddManufacturer() {
        showManufacturerDialog(null);
    }

    @FXML
    public void handleEditManufacturer() {
        ManufacturerMaster selected = tblManufacturers.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a Manufacturer to edit.");
            return;
        }
        showManufacturerDialog(selected);
    }

    @FXML
    public void handleDeleteManufacturer() {
        ManufacturerMaster selected = tblManufacturers.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a Manufacturer to delete.");
            return;
        }
        if (confirmDelete("Delete Manufacturer", "Are you sure you want to delete manufacturer '" + selected.getName() + "'?")) {
            try {
                masteryService.deleteManufacturer(selected.getId());
                handleRefreshManufacturers();
            } catch (Exception e) {
                showAlert("Delete Error", "Cannot delete manufacturer: " + e.getMessage());
            }
        }
    }

    private void showManufacturerDialog(ManufacturerMaster existing) {
        Dialog<ManufacturerMaster> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add Manufacturer Master" : "Edit Manufacturer Master");
        dialog.setHeaderText(existing == null ? "Create New Pharmaceutical Manufacturer" : "Modify Manufacturer Details");

        ButtonType btnSaveType = new ButtonType(existing == null ? "Create" : "Update", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSaveType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 30, 10, 10));

        TextField txtName = new TextField(existing != null ? existing.getName() : "");
        TextField txtCode = new TextField(existing != null ? existing.getCode() : "");
        TextField txtContact = new TextField(existing != null ? existing.getContactPerson() : "");
        TextField txtPhone = new TextField(existing != null ? existing.getPhone() : "");
        TextField txtEmail = new TextField(existing != null ? existing.getEmail() : "");
        TextField txtAddress = new TextField(existing != null ? existing.getAddress() : "");

        grid.add(new Label("Manufacturer Name *:"), 0, 0);
        grid.add(txtName, 1, 0);
        grid.add(new Label("Code:"), 0, 1);
        grid.add(txtCode, 1, 1);
        grid.add(new Label("Contact Person:"), 0, 2);
        grid.add(txtContact, 1, 2);
        grid.add(new Label("Phone:"), 0, 3);
        grid.add(txtPhone, 1, 3);
        grid.add(new Label("Email:"), 0, 4);
        grid.add(txtEmail, 1, 4);
        grid.add(new Label("Address:"), 0, 5);
        grid.add(txtAddress, 1, 5);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(b -> {
            if (b == btnSaveType) {
                try {
                    return masteryService.saveManufacturer(
                        existing != null ? existing.getId() : null,
                        txtName.getText(),
                        txtCode.getText(),
                        txtContact.getText(),
                        txtPhone.getText(),
                        txtEmail.getText(),
                        txtAddress.getText()
                    );
                } catch (Exception ex) {
                    showAlert("Validation Error", ex.getMessage());
                    return null;
                }
            }
            return null;
        });

        Optional<ManufacturerMaster> res = dialog.showAndWait();
        res.ifPresent(m -> handleRefreshManufacturers());
    }

    // ==========================================
    // PRODUCT TYPE ACTIONS
    // ==========================================
    @FXML
    public void handleRefreshProductTypes() {
        productTypeList.setAll(masteryService.getAllProductTypes());
    }

    private void filterProductTypes(String query) {
        if (query == null || query.trim().isEmpty()) {
            handleRefreshProductTypes();
            return;
        }
        String q = query.trim().toLowerCase();
        productTypeList.setAll(masteryService.getAllProductTypes().stream()
            .filter(pt -> (pt.getName() != null && pt.getName().toLowerCase().contains(q)) ||
                          (pt.getCode() != null && pt.getCode().toLowerCase().contains(q)))
            .toList());
    }

    @FXML
    public void handleAddProductType() {
        showProductTypeDialog(null);
    }

    @FXML
    public void handleEditProductType() {
        ProductTypeMaster selected = tblProductTypes.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a Product Type to edit.");
            return;
        }
        showProductTypeDialog(selected);
    }

    @FXML
    public void handleDeleteProductType() {
        ProductTypeMaster selected = tblProductTypes.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a Product Type to delete.");
            return;
        }
        if (confirmDelete("Delete Product Type", "Are you sure you want to delete Product Type '" + selected.getName() + "'?")) {
            try {
                masteryService.deleteProductType(selected.getId());
                handleRefreshProductTypes();
            } catch (Exception e) {
                showAlert("Delete Error", "Cannot delete product type: " + e.getMessage());
            }
        }
    }

    private void showProductTypeDialog(ProductTypeMaster existing) {
        Dialog<ProductTypeMaster> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add Product Type Master" : "Edit Product Type Master");
        dialog.setHeaderText(existing == null ? "Define New Dosage Form / Product Type" : "Modify Product Type Details");

        ButtonType btnSaveType = new ButtonType(existing == null ? "Create" : "Update", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSaveType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 30, 10, 10));

        TextField txtName = new TextField(existing != null ? existing.getName() : "");
        TextField txtCode = new TextField(existing != null ? existing.getCode() : "");
        TextField txtDesc = new TextField(existing != null ? existing.getDescription() : "");

        grid.add(new Label("Type / Form (e.g. TABLET) *:"), 0, 0);
        grid.add(txtName, 1, 0);
        grid.add(new Label("Short Code (e.g. TAB):"), 0, 1);
        grid.add(txtCode, 1, 1);
        grid.add(new Label("Description:"), 0, 2);
        grid.add(txtDesc, 1, 2);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(b -> {
            if (b == btnSaveType) {
                try {
                    return masteryService.saveProductType(
                        existing != null ? existing.getId() : null,
                        txtName.getText(),
                        txtCode.getText(),
                        txtDesc.getText()
                    );
                } catch (Exception ex) {
                    showAlert("Validation Error", ex.getMessage());
                    return null;
                }
            }
            return null;
        });

        Optional<ProductTypeMaster> res = dialog.showAndWait();
        res.ifPresent(pt -> handleRefreshProductTypes());
    }

    // ==========================================
    // SUPPLIER ACTIONS
    // ==========================================
    @FXML
    public void handleRefreshSuppliers() {
        supplierList.setAll(masteryService.getAllSuppliers());
    }

    private void filterSuppliers(String query) {
        if (query == null || query.trim().isEmpty()) {
            handleRefreshSuppliers();
            return;
        }
        String q = query.trim().toLowerCase();
        supplierList.setAll(masteryService.getAllSuppliers().stream()
            .filter(s -> (s.getCompanyName() != null && s.getCompanyName().toLowerCase().contains(q)) ||
                         (s.getGstin() != null && s.getGstin().toLowerCase().contains(q)))
            .toList());
    }

    @FXML
    public void handleAddSupplier() {
        showSupplierDialog(null);
    }

    @FXML
    public void handleEditSupplier() {
        Vendor selected = tblSuppliers.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a Supplier to edit.");
            return;
        }
        showSupplierDialog(selected);
    }

    @FXML
    public void handleDeleteSupplier() {
        Vendor selected = tblSuppliers.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a Supplier to delete.");
            return;
        }
        if (confirmDelete("Delete Supplier", "Are you sure you want to delete supplier '" + selected.getCompanyName() + "'?")) {
            try {
                masteryService.deleteSupplier(selected.getId());
                handleRefreshSuppliers();
            } catch (Exception e) {
                showAlert("Delete Error", "Cannot delete supplier: " + e.getMessage());
            }
        }
    }

    private void showSupplierDialog(Vendor existing) {
        Dialog<Vendor> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add Supplier Master" : "Edit Supplier Master");
        dialog.setHeaderText(existing == null ? "Register New Pharmaceutical Vendor / Supplier" : "Modify Supplier Details");

        ButtonType btnSaveType = new ButtonType(existing == null ? "Create" : "Update", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSaveType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 30, 10, 10));

        TextField txtName = new TextField(existing != null ? existing.getCompanyName() : "");
        TextField txtGstin = new TextField(existing != null ? existing.getGstin() : "");
        TextField txtContact = new TextField(existing != null ? existing.getContactPerson() : "");
        TextField txtPhone = new TextField(existing != null ? existing.getPhone() : "");
        TextField txtEmail = new TextField(existing != null ? existing.getEmail() : "");
        TextField txtAddress = new TextField(existing != null ? existing.getAddress() : "");

        grid.add(new Label("Company Name *:"), 0, 0);
        grid.add(txtName, 1, 0);
        grid.add(new Label("GSTIN (15 chars):"), 0, 1);
        grid.add(txtGstin, 1, 1);
        grid.add(new Label("Contact Person:"), 0, 2);
        grid.add(txtContact, 1, 2);
        grid.add(new Label("Phone:"), 0, 3);
        grid.add(txtPhone, 1, 3);
        grid.add(new Label("Email:"), 0, 4);
        grid.add(txtEmail, 1, 4);
        grid.add(new Label("Address:"), 0, 5);
        grid.add(txtAddress, 1, 5);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(b -> {
            if (b == btnSaveType) {
                try {
                    return masteryService.saveSupplier(
                        existing != null ? existing.getId() : null,
                        txtName.getText(),
                        txtGstin.getText(),
                        txtContact.getText(),
                        txtPhone.getText(),
                        txtEmail.getText(),
                        txtAddress.getText()
                    );
                } catch (Exception ex) {
                    showAlert("Validation Error", ex.getMessage());
                    return null;
                }
            }
            return null;
        });

        Optional<Vendor> res = dialog.showAndWait();
        res.ifPresent(v -> handleRefreshSuppliers());
    }

    // ==========================================
    // DOCTORS & CUSTOMERS ACTIONS
    // ==========================================
    public void refreshDoctorsAndCustomers() {
        doctorList.setAll(masteryService.getAllDoctors());
        customerList.setAll(masteryService.getAllCustomers());
    }

    @FXML
    public void handleAddDoctor() {
        showDoctorDialog(null);
    }

    @FXML
    public void handleEditDoctor() {
        Doctor selected = tblDoctors.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a Doctor from the table.");
            return;
        }
        showDoctorDialog(selected);
    }

    @FXML
    public void handleDeleteDoctor() {
        Doctor selected = tblDoctors.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a Doctor to delete.");
            return;
        }
        if (confirmDelete("Delete Doctor", "Are you sure you want to delete doctor '" + selected.getName() + "'?")) {
            try {
                masteryService.deleteDoctor(selected.getId());
                refreshDoctorsAndCustomers();
            } catch (Exception e) {
                showAlert("Delete Error", "Cannot delete doctor: " + e.getMessage());
            }
        }
    }

    private void showDoctorDialog(Doctor existing) {
        Dialog<Doctor> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add Doctor Master" : "Edit Doctor Master");
        dialog.setHeaderText("Registered Medical Practitioner (Form 35 Compliance)");

        ButtonType btnSaveType = new ButtonType(existing == null ? "Create" : "Update", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSaveType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 30, 10, 10));

        TextField txtName = new TextField(existing != null ? existing.getName() : "");
        TextField txtReg = new TextField(existing != null ? existing.getRegistrationNumber() : "");
        TextField txtHosp = new TextField(existing != null ? existing.getHospital() : "");
        TextField txtPhone = new TextField(existing != null ? existing.getPhone() : "");

        grid.add(new Label("Doctor Full Name *:"), 0, 0);
        grid.add(txtName, 1, 0);
        grid.add(new Label("Medical Council Reg No *:"), 0, 1);
        grid.add(txtReg, 1, 1);
        grid.add(new Label("Hospital / Clinic:"), 0, 2);
        grid.add(txtHosp, 1, 2);
        grid.add(new Label("Phone:"), 0, 3);
        grid.add(txtPhone, 1, 3);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(b -> {
            if (b == btnSaveType) {
                try {
                    return masteryService.saveDoctor(
                        existing != null ? existing.getId() : null,
                        txtName.getText(),
                        txtReg.getText(),
                        txtHosp.getText(),
                        txtPhone.getText()
                    );
                } catch (Exception ex) {
                    showAlert("Validation Error", ex.getMessage());
                    return null;
                }
            }
            return null;
        });

        Optional<Doctor> res = dialog.showAndWait();
        res.ifPresent(d -> refreshDoctorsAndCustomers());
    }

    @FXML
    public void handleAddCustomer() {
        showCustomerDialog(null);
    }

    @FXML
    public void handleEditCustomer() {
        Customer selected = tblCustomers.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a Customer from the table.");
            return;
        }
        showCustomerDialog(selected);
    }

    @FXML
    public void handleDeleteCustomer() {
        Customer selected = tblCustomers.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a Customer to delete.");
            return;
        }
        if (confirmDelete("Delete Customer", "Are you sure you want to delete customer '" + selected.getName() + "'?")) {
            try {
                masteryService.deleteCustomer(selected.getId());
                refreshDoctorsAndCustomers();
            } catch (Exception e) {
                showAlert("Delete Error", "Cannot delete customer: " + e.getMessage());
            }
        }
    }

    private void showCustomerDialog(Customer existing) {
        Dialog<Customer> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add Customer Master" : "Edit Customer Master");
        dialog.setHeaderText("Customer / Patient Master Data");

        ButtonType btnSaveType = new ButtonType(existing == null ? "Create" : "Update", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSaveType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 30, 10, 10));

        TextField txtName = new TextField(existing != null ? existing.getName() : "");
        TextField txtPhone = new TextField(existing != null ? existing.getPhone() : "");
        TextField txtGstin = new TextField(existing != null ? existing.getGstin() : "");
        TextField txtAddress = new TextField(existing != null ? existing.getAddress() : "");

        grid.add(new Label("Customer Name *:"), 0, 0);
        grid.add(txtName, 1, 0);
        grid.add(new Label("Phone / Mobile:"), 0, 1);
        grid.add(txtPhone, 1, 1);
        grid.add(new Label("GSTIN (Optional):"), 0, 2);
        grid.add(txtGstin, 1, 2);
        grid.add(new Label("Address:"), 0, 3);
        grid.add(txtAddress, 1, 3);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(b -> {
            if (b == btnSaveType) {
                try {
                    return masteryService.saveCustomer(
                        existing != null ? existing.getId() : null,
                        txtName.getText(),
                        txtPhone.getText(),
                        txtGstin.getText(),
                        txtAddress.getText()
                    );
                } catch (Exception ex) {
                    showAlert("Validation Error", ex.getMessage());
                    return null;
                }
            }
            return null;
        });

        Optional<Customer> res = dialog.showAndWait();
        res.ifPresent(c -> refreshDoctorsAndCustomers());
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private boolean confirmDelete(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        Optional<ButtonType> res = alert.showAndWait();
        return res.isPresent() && res.get() == ButtonType.OK;
    }
}
