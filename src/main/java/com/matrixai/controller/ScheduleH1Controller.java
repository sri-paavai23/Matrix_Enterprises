package com.matrixai.controller;

import com.matrixai.reporting.ExcelExportService;
import com.matrixai.service.ScheduleH1Service;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class ScheduleH1Controller {

    private static final Logger log = LoggerFactory.getLogger(ScheduleH1Controller.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private DatePicker dtFromDate;
    @FXML private DatePicker dtToDate;
    @FXML private Label lblSummaryMetrics;

    @FXML private TableView<ScheduleH1Service.ScheduleH1Entry> tblScheduleH1;
    @FXML private TableColumn<ScheduleH1Service.ScheduleH1Entry, Integer> colSerial;
    @FXML private TableColumn<ScheduleH1Service.ScheduleH1Entry, String> colDate;
    @FXML private TableColumn<ScheduleH1Service.ScheduleH1Entry, String> colInvoice;
    @FXML private TableColumn<ScheduleH1Service.ScheduleH1Entry, String> colPatient;
    @FXML private TableColumn<ScheduleH1Service.ScheduleH1Entry, String> colDoctor;
    @FXML private TableColumn<ScheduleH1Service.ScheduleH1Entry, String> colDoctorReg;
    @FXML private TableColumn<ScheduleH1Service.ScheduleH1Entry, String> colDrug;
    @FXML private TableColumn<ScheduleH1Service.ScheduleH1Entry, String> colManufacturer;
    @FXML private TableColumn<ScheduleH1Service.ScheduleH1Entry, String> colBatch;
    @FXML private TableColumn<ScheduleH1Service.ScheduleH1Entry, String> colExpiry;
    @FXML private TableColumn<ScheduleH1Service.ScheduleH1Entry, Integer> colQty;
    @FXML private TableColumn<ScheduleH1Service.ScheduleH1Entry, BigDecimal> colRate;
    @FXML private TableColumn<ScheduleH1Service.ScheduleH1Entry, BigDecimal> colTotal;

    private final ScheduleH1Service scheduleH1Service;
    private final ExcelExportService excelExportService;

    private final ObservableList<ScheduleH1Service.ScheduleH1Entry> entryList = FXCollections.observableArrayList();

    public ScheduleH1Controller(ScheduleH1Service scheduleH1Service,
                                ExcelExportService excelExportService) {
        this.scheduleH1Service = scheduleH1Service;
        this.excelExportService = excelExportService;
    }

    @FXML
    public void initialize() {
        dtFromDate.setValue(LocalDate.now().withDayOfMonth(1));
        dtToDate.setValue(LocalDate.now());

        setupTable();
        handleFilterRegister();
    }

    private void setupTable() {
        colSerial.setCellValueFactory(new PropertyValueFactory<>("serialNo"));
        colDate.setCellValueFactory(cellData -> {
            LocalDateTime dt = cellData.getValue().date;
            return new javafx.beans.property.SimpleStringProperty(dt != null ? dt.format(DATE_FMT) : "-");
        });
        colInvoice.setCellValueFactory(new PropertyValueFactory<>("invoiceNumber"));
        colPatient.setCellValueFactory(new PropertyValueFactory<>("patientName"));
        colDoctor.setCellValueFactory(new PropertyValueFactory<>("doctorName"));
        colDoctorReg.setCellValueFactory(new PropertyValueFactory<>("doctorRegNo"));
        colDrug.setCellValueFactory(new PropertyValueFactory<>("drugName"));
        colManufacturer.setCellValueFactory(new PropertyValueFactory<>("manufacturer"));
        colBatch.setCellValueFactory(new PropertyValueFactory<>("batchNumber"));
        colExpiry.setCellValueFactory(cellData -> {
            LocalDate exp = cellData.getValue().expiryDate;
            return new javafx.beans.property.SimpleStringProperty(exp != null ? exp.format(DATE_FMT) : "-");
        });
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colRate.setCellValueFactory(new PropertyValueFactory<>("rate"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));

        tblScheduleH1.setItems(entryList);
    }

    @FXML
    public void handleFilterRegister() {
        LocalDate from = dtFromDate.getValue() != null ? dtFromDate.getValue() : LocalDate.now().minusMonths(1);
        LocalDate to = dtToDate.getValue() != null ? dtToDate.getValue() : LocalDate.now();

        List<ScheduleH1Service.ScheduleH1Entry> entries = scheduleH1Service.getInspectionRegister(
            from.atStartOfDay(),
            to.atTime(23, 59, 59)
        );

        entryList.setAll(entries);

        int totalUnits = entries.stream().mapToInt(e -> e.quantity).sum();
        long uniquePatients = entries.stream().map(e -> e.patientName).distinct().count();
        long uniqueDoctors = entries.stream().map(e -> e.doctorName).distinct().count();

        lblSummaryMetrics.setText(String.format("Entries: %d | Total Units Dispensed: %d | Patients: %d | Doctors: %d",
            entries.size(), totalUnits, uniquePatients, uniqueDoctors));
    }

    @FXML
    public void handleExportExcel() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Schedule H1 Form 35 Register");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Workbook (*.xlsx)", "*.xlsx"));
        chooser.setInitialFileName("Schedule_H1_Register_Form35_" + LocalDate.now() + ".xlsx");
        File file = chooser.showSaveDialog(tblScheduleH1.getScene().getWindow());

        if (file != null) {
            try {
                byte[] bytes = excelExportService.exportScheduleH1Register(entryList);
                try (FileOutputStream fos = new FileOutputStream(file)) {
                    fos.write(bytes);
                }
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Export Complete");
                alert.setHeaderText(null);
                alert.setContentText("Form 35 Register exported successfully to:\n" + file.getAbsolutePath());
                alert.showAndWait();
            } catch (Exception e) {
                log.error("Failed to export Form 35", e);
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Export Failed");
                alert.setHeaderText(null);
                alert.setContentText(e.getMessage());
                alert.showAndWait();
            }
        }
    }
}

