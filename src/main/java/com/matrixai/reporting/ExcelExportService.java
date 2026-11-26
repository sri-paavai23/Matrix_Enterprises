package com.matrixai.reporting;

import com.matrixai.service.FifoInventoryService;
import com.matrixai.service.GstComplianceService;
import com.matrixai.service.ScheduleH1Service;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ExcelExportService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    /**
     * Form 35 Schedule H1 Inspection Register Export
     */
    public byte[] exportScheduleH1Register(List<ScheduleH1Service.ScheduleH1Entry> entries) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Schedule H1 Register");

            // Header Style
            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(font);
            headerStyle.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);

            // Title Row
            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("FORM 35 - SCHEDULE H1 DRUGS INSPECTION REGISTER (DRUGS & COSMETICS ACT)");

            String[] columns = {
                "S.No", "Date", "Invoice No", "Patient Name", "Patient Address",
                "Doctor Name", "Doctor Reg No", "Drug Name", "Manufacturer",
                "Batch No", "Expiry Date", "Qty Dispensed", "Rate (Rs)", "Total Amount (Rs)"
            };

            Row headerRow = sheet.createRow(2);
            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 3;
            for (ScheduleH1Service.ScheduleH1Entry entry : entries) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(entry.serialNo);
                row.createCell(1).setCellValue(entry.date != null ? entry.date.format(DATE_FMT) : "");
                row.createCell(2).setCellValue(entry.invoiceNumber);
                row.createCell(3).setCellValue(entry.patientName);
                row.createCell(4).setCellValue(entry.patientAddress);
                row.createCell(5).setCellValue(entry.doctorName);
                row.createCell(6).setCellValue(entry.doctorRegNo);
                row.createCell(7).setCellValue(entry.drugName);
                row.createCell(8).setCellValue(entry.manufacturer);
                row.createCell(9).setCellValue(entry.batchNumber);
                row.createCell(10).setCellValue(entry.expiryDate != null ? entry.expiryDate.format(DATE_FMT) : "");
                row.createCell(11).setCellValue(entry.quantity);
                row.createCell(12).setCellValue(entry.rate.doubleValue());
                row.createCell(13).setCellValue(entry.total.doubleValue());
            }

            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        }
    }

    /**
     * Stock Valuation & Expiry Status Export
     */
    public byte[] exportStockValuation(List<FifoInventoryService.StockValuationItem> items) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Stock Valuation");

            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);

            String[] columns = {
                "Medicine Name", "Dosage Form", "Category", "Batch No", "Expiry Date",
                "Rack", "Current Stock", "Purchase Price", "MRP",
                "Purchase Valuation (Rs)", "Retail Valuation (Rs)"
            };

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (FifoInventoryService.StockValuationItem item : items) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(item.productName);
                row.createCell(1).setCellValue(item.dosageForm != null ? item.dosageForm : "");
                row.createCell(2).setCellValue(item.category != null ? item.category : "");
                row.createCell(3).setCellValue(item.batchNumber);
                row.createCell(4).setCellValue(item.expiryDate != null ? item.expiryDate.format(DATE_FMT) : "");
                row.createCell(5).setCellValue(item.rackLocation != null ? item.rackLocation : "");
                row.createCell(6).setCellValue(item.currentStock);
                row.createCell(7).setCellValue(item.purchasePrice.doubleValue());
                row.createCell(8).setCellValue(item.mrp.doubleValue());
                row.createCell(9).setCellValue(item.totalPurchaseValue.doubleValue());
                row.createCell(10).setCellValue(item.totalRetailValue.doubleValue());
            }

            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        }
    }

    /**
     * Sales Tax Register (Outward Supplies) Excel Export
     */
    public byte[] exportSalesTaxRegister(List<GstComplianceService.SalesTaxRegisterRow> rows) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Sales Tax Register");

            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(font);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);

            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("SALES TAX REGISTER (OUTWARD SUPPLIES - GSTR-1)");

            String[] columns = {
                "Invoice No", "Date", "Customer Name", "Customer GSTIN", "Place of Supply",
                "Supply Type", "Payment Mode", "Taxable Value (Rs)", "CGST (Rs)", "SGST (Rs)",
                "IGST (Rs)", "Total Tax (Rs)", "Invoice Total (Rs)"
            };

            Row headerRow = sheet.createRow(2);
            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 3;
            for (GstComplianceService.SalesTaxRegisterRow r : rows) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(r.invoiceNumber);
                row.createCell(1).setCellValue(r.invoiceDate != null ? r.invoiceDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")) : "");
                row.createCell(2).setCellValue(r.customerName);
                row.createCell(3).setCellValue(r.customerGstin);
                row.createCell(4).setCellValue(r.placeOfSupply);
                row.createCell(5).setCellValue(r.supplyType);
                row.createCell(6).setCellValue(r.paymentMode);
                row.createCell(7).setCellValue(r.taxableValue.doubleValue());
                row.createCell(8).setCellValue(r.cgstAmount.doubleValue());
                row.createCell(9).setCellValue(r.sgstAmount.doubleValue());
                row.createCell(10).setCellValue(r.igstAmount.doubleValue());
                row.createCell(11).setCellValue(r.totalTax.doubleValue());
                row.createCell(12).setCellValue(r.invoiceTotal.doubleValue());
            }

            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        }
    }

    /**
     * Purchase Tax Register (Inward Supplies / ITC) Excel Export
     */
    public byte[] exportPurchaseTaxRegister(List<GstComplianceService.PurchaseTaxRegisterRow> rows) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Purchase Tax Register");

            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(font);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);

            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("PURCHASE TAX REGISTER (INWARD SUPPLIES & ITC - GSTR-2B)");

            String[] columns = {
                "Bill No", "Date", "Vendor Name", "Vendor GSTIN", "Place of Supply",
                "Supply Type", "Taxable Value (Rs)", "Input CGST (Rs)", "Input SGST (Rs)",
                "Input IGST (Rs)", "Total ITC (Rs)", "Bill Total (Rs)", "ITC Eligibility"
            };

            Row headerRow = sheet.createRow(2);
            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 3;
            for (GstComplianceService.PurchaseTaxRegisterRow r : rows) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(r.billNumber);
                row.createCell(1).setCellValue(r.billDate != null ? r.billDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")) : "");
                row.createCell(2).setCellValue(r.vendorName);
                row.createCell(3).setCellValue(r.vendorGstin);
                row.createCell(4).setCellValue(r.placeOfSupply);
                row.createCell(5).setCellValue(r.supplyType);
                row.createCell(6).setCellValue(r.taxableValue.doubleValue());
                row.createCell(7).setCellValue(r.inputCgst.doubleValue());
                row.createCell(8).setCellValue(r.inputSgst.doubleValue());
                row.createCell(9).setCellValue(r.inputIgst.doubleValue());
                row.createCell(10).setCellValue(r.totalTax.doubleValue());
                row.createCell(11).setCellValue(r.billTotal.doubleValue());
                row.createCell(12).setCellValue(r.itcEligibility);
            }

            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        }
    }
}

