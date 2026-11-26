package com.matrixai.reporting;

import com.matrixai.entity.BusinessSettings;
import com.matrixai.entity.Sale;
import com.matrixai.entity.SaleItem;
import com.matrixai.repository.BusinessSettingsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.print.*;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

/**
 * Direct ESC/POS byte sequence generation for 80mm and 58mm thermal receipt printers.
 * Allows zero-delay instant counter printing without browser dialog popups.
 */
@Component
public class EscPosThermalPrinter {

    private static final Logger log = LoggerFactory.getLogger(EscPosThermalPrinter.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter EXP_FMT = DateTimeFormatter.ofPattern("MM/yy");

    // Standard ESC/POS Command bytes
    public static final byte[] INIT = {0x1B, 0x40};
    public static final byte[] ALIGN_CENTER = {0x1B, 0x61, 0x01};
    public static final byte[] ALIGN_LEFT = {0x1B, 0x61, 0x00};
    public static final byte[] ALIGN_RIGHT = {0x1B, 0x61, 0x02};
    public static final byte[] BOLD_ON = {0x1B, 0x45, 0x01};
    public static final byte[] BOLD_OFF = {0x1B, 0x45, 0x00};
    public static final byte[] DOUBLE_SIZE = {0x1B, 0x21, 0x30};
    public static final byte[] NORMAL_SIZE = {0x1B, 0x21, 0x00};
    public static final byte[] FEED_CUT = {0x1D, 0x56, 0x41, 0x03}; // Feed 3 lines & partial cut

    private final BusinessSettingsRepository settingsRepository;

    public EscPosThermalPrinter(BusinessSettingsRepository settingsRepository) {
        this.settingsRepository = settingsRepository;
    }

    /**
     * Builds ESC/POS 80mm byte stream for a sale transaction.
     */
    public byte[] generateEscPosReceipt(Sale sale) throws IOException {
        BusinessSettings settings = settingsRepository.findAll().stream().findFirst().orElse(null);
        String pharmacyName = settings != null && settings.getName() != null ? settings.getName() : "SHREE VELAMMAL PHARMACY";
        String address = settings != null && settings.getAddress() != null ? settings.getAddress() : "14, Sannathi Street, Madurai";
        String gstin = settings != null && settings.getGstin() != null ? settings.getGstin() : "33AABCU9603R1ZM";
        String dl20b = settings != null && settings.getDl20b() != null ? settings.getDl20b() : "TN-MD-20B-12345";
        String dl21b = settings != null && settings.getDl21b() != null ? settings.getDl21b() : "TN-MD-21B-67890";

        ByteArrayOutputStream out = new ByteArrayOutputStream();

        // 1. Initialize
        out.write(INIT);

        // 2. Header
        out.write(ALIGN_CENTER);
        out.write(BOLD_ON);
        out.write(DOUBLE_SIZE);
        out.write((pharmacyName + "\n").getBytes(StandardCharsets.UTF_8));
        out.write(NORMAL_SIZE);
        out.write(BOLD_OFF);
        out.write((address + "\n").getBytes(StandardCharsets.UTF_8));
        out.write(("GSTIN: " + gstin + "\n").getBytes(StandardCharsets.UTF_8));
        out.write(("D.L. Nos: " + dl20b + " / " + dl21b + "\n").getBytes(StandardCharsets.UTF_8));
        out.write("------------------------------------------------\n".getBytes(StandardCharsets.UTF_8));
        out.write(BOLD_ON);
        out.write("TAX INVOICE / CASH MEMO\n".getBytes(StandardCharsets.UTF_8));
        out.write(BOLD_OFF);
        out.write("------------------------------------------------\n".getBytes(StandardCharsets.UTF_8));

        // 3. Invoice & Customer details
        out.write(ALIGN_LEFT);
        String invLine = String.format("Invoice: %-18s Date: %s\n",
            sale.getInvoiceNumber(),
            sale.getCreatedAt() != null ? sale.getCreatedAt().format(DATE_FMT) : "");
        out.write(invLine.getBytes(StandardCharsets.UTF_8));

        if (sale.getCustomer() != null) {
            out.write(String.format("Patient: %-20s Ph: %s\n",
                sale.getCustomer().getName(),
                sale.getCustomer().getPhone() != null ? sale.getCustomer().getPhone() : "-").getBytes(StandardCharsets.UTF_8));
        }

        if (sale.getDoctor() != null || sale.getPrescriptionDoctorName() != null) {
            String docName = sale.getDoctor() != null ? sale.getDoctor().getName() : sale.getPrescriptionDoctorName();
            String docReg = sale.getDoctor() != null ? sale.getDoctor().getRegistrationNumber() : sale.getPrescriptionDoctorRegNo();
            out.write(String.format("Doctor : %-20s Reg: %s\n", docName, (docReg != null ? docReg : "-")).getBytes(StandardCharsets.UTF_8));
        }

        // 4. Line items table
        out.write("------------------------------------------------\n".getBytes(StandardCharsets.UTF_8));
        out.write("ITEM                 BATCH    EXP   QTY   MRP    AMT\n".getBytes(StandardCharsets.UTF_8));
        out.write("------------------------------------------------\n".getBytes(StandardCharsets.UTF_8));

        boolean hasH1 = false;
        for (SaleItem item : sale.getItems()) {
            String prodName = item.getProduct() != null ? item.getProduct().getName() : "Medicine";
            if (item.getProduct() != null && Boolean.TRUE.equals(item.getProduct().getIsScheduleH1())) {
                prodName = "*H1* " + prodName;
                hasH1 = true;
            }
            if (prodName.length() > 20) {
                prodName = prodName.substring(0, 19) + ".";
            }

            String batchNo = item.getBatch() != null ? item.getBatch().getBatchNumber() : "-";
            if (batchNo.length() > 8) batchNo = batchNo.substring(0, 8);

            String expStr = (item.getBatch() != null && item.getBatch().getExpiryDate() != null)
                ? item.getBatch().getExpiryDate().format(EXP_FMT) : "--/--";

            String line = String.format("%-20s %-8s %-5s %3d %6.2f %7.2f\n",
                prodName,
                batchNo,
                expStr,
                item.getQuantity(),
                item.getUnitPrice(),
                item.getTotalAmount());
            out.write(line.getBytes(StandardCharsets.UTF_8));
        }

        // 5. Totals & Tax Breakup
        out.write("------------------------------------------------\n".getBytes(StandardCharsets.UTF_8));
        out.write(String.format("Subtotal (Taxable):             Rs. %12.2f\n", sale.getSubtotal()).getBytes(StandardCharsets.UTF_8));
        out.write(String.format("CGST:                           Rs. %12.2f\n", sale.getCgst()).getBytes(StandardCharsets.UTF_8));
        out.write(String.format("SGST:                           Rs. %12.2f\n", sale.getSgst()).getBytes(StandardCharsets.UTF_8));
        if (sale.getIgst() != null && sale.getIgst().compareTo(java.math.BigDecimal.ZERO) > 0) {
            out.write(String.format("IGST:                           Rs. %12.2f\n", sale.getIgst()).getBytes(StandardCharsets.UTF_8));
        }
        if (sale.getRoundOff() != null && sale.getRoundOff().compareTo(java.math.BigDecimal.ZERO) != 0) {
            out.write(String.format("Round Off:                      Rs. %12.2f\n", sale.getRoundOff()).getBytes(StandardCharsets.UTF_8));
        }

        out.write("------------------------------------------------\n".getBytes(StandardCharsets.UTF_8));
        out.write(BOLD_ON);
        out.write(String.format("NET AMOUNT PAYABLE:             Rs. %12.2f\n", sale.getTotalAmount()).getBytes(StandardCharsets.UTF_8));
        out.write(BOLD_OFF);
        out.write("------------------------------------------------\n".getBytes(StandardCharsets.UTF_8));
        out.write(String.format("Payment Mode: %-15s Status: %s\n", sale.getPaymentMethod(), sale.getPaymentStatus()).getBytes(StandardCharsets.UTF_8));

        if (hasH1) {
            out.write(BOLD_ON);
            out.write("[*H1* SCHEDULE H1 DRUG - DISPENSED AS PER RULES]\n".getBytes(StandardCharsets.UTF_8));
            out.write(BOLD_OFF);
        }

        // 6. Footer & Cut
        out.write(ALIGN_CENTER);
        out.write("\nThank you for choosing Shree Velammal Pharmacy!\n".getBytes(StandardCharsets.UTF_8));
        out.write("Wishing you a speedy recovery.\n\n".getBytes(StandardCharsets.UTF_8));
        out.write(FEED_CUT);

        return out.toByteArray();
    }

    /**
     * Sends the ESC/POS payload to a designated printer or default print service.
     */
    public boolean printReceipt(Sale sale) {
        try {
            byte[] bytes = generateEscPosReceipt(sale);
            PrintService defaultService = PrintServiceLookup.lookupDefaultPrintService();
            if (defaultService == null) {
                log.info("No physical printer found. ESC/POS receipt generated ({} bytes) successfully.", bytes.length);
                return true;
            }

            DocFlavor flavor = DocFlavor.BYTE_ARRAY.AUTOSENSE;
            Doc doc = new SimpleDoc(bytes, flavor, null);
            DocPrintJob job = defaultService.createPrintJob();
            job.print(doc, null);
            log.info("Receipt for invoice {} sent to printer {}", sale.getInvoiceNumber(), defaultService.getName());
            return true;
        } catch (Exception e) {
            log.error("Failed to stream ESC/POS receipt for invoice {}", sale.getInvoiceNumber(), e);
            return false;
        }
    }
}

