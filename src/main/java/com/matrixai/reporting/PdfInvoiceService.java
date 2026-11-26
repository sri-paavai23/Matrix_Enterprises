package com.matrixai.reporting;

import com.matrixai.entity.BusinessSettings;
import com.matrixai.entity.Sale;
import com.matrixai.entity.SaleItem;
import com.matrixai.repository.BusinessSettingsRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

@Service
public class PdfInvoiceService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter EXP_FMT = DateTimeFormatter.ofPattern("MM/yyyy");

    private final BusinessSettingsRepository settingsRepository;

    public PdfInvoiceService(BusinessSettingsRepository settingsRepository) {
        this.settingsRepository = settingsRepository;
    }

    public byte[] generateInvoicePdf(Sale sale) throws IOException {
        BusinessSettings settings = settingsRepository.findAll().stream().findFirst().orElse(null);
        String pharmacyName = settings != null && settings.getName() != null ? settings.getName() : "SHREE VELAMMAL PHARMACY";
        String address = settings != null && settings.getAddress() != null ? settings.getAddress() : "14, Sannathi Street, Madurai";
        String gstin = settings != null && settings.getGstin() != null ? settings.getGstin() : "33AABCU9603R1ZM";
        String dl20b = settings != null && settings.getDl20b() != null ? settings.getDl20b() : "TN-MD-20B-12345";
        String dl21b = settings != null && settings.getDl21b() != null ? settings.getDl21b() : "TN-MD-21B-67890";

        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font fontRegular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            try (PDPageContentStream content = new PDPageContentStream(doc, page)) {
                float y = 790;
                float margin = 40;
                float width = PDRectangle.A4.getWidth() - 2 * margin;

                // Pharmacy Header
                content.beginText();
                content.setFont(fontBold, 16);
                content.newLineAtOffset(margin, y);
                content.showText(pharmacyName);
                content.endText();

                y -= 16;
                content.beginText();
                content.setFont(fontRegular, 9);
                content.newLineAtOffset(margin, y);
                content.showText(address + " | GSTIN: " + gstin + " | D.L. Nos: " + dl20b + ", " + dl21b);
                content.endText();

                y -= 14;
                content.setLineWidth(1.0f);
                content.moveTo(margin, y);
                content.lineTo(margin + width, y);
                content.stroke();

                // Invoice metadata
                y -= 18;
                content.beginText();
                content.setFont(fontBold, 11);
                content.newLineAtOffset(margin, y);
                content.showText("TAX INVOICE");
                content.endText();

                content.beginText();
                content.setFont(fontRegular, 9);
                content.newLineAtOffset(margin + 200, y);
                content.showText("Invoice No: " + sale.getInvoiceNumber());
                content.endText();

                content.beginText();
                content.setFont(fontRegular, 9);
                content.newLineAtOffset(margin + 380, y);
                content.showText("Date: " + (sale.getCreatedAt() != null ? sale.getCreatedAt().format(DATE_FMT) : ""));
                content.endText();

                // Patient & Doctor
                y -= 16;
                String patientStr = "Patient: " + (sale.getCustomer() != null ? sale.getCustomer().getName() : "Counter Walk-in");
                if (sale.getCustomer() != null && sale.getCustomer().getPhone() != null) {
                    patientStr += " (" + sale.getCustomer().getPhone() + ")";
                }
                content.beginText();
                content.setFont(fontRegular, 9);
                content.newLineAtOffset(margin, y);
                content.showText(patientStr);
                content.endText();

                String docStr = "Doctor: " + (sale.getDoctor() != null ? sale.getDoctor().getName() :
                    (sale.getPrescriptionDoctorName() != null ? sale.getPrescriptionDoctorName() : "Self / OTC"));
                content.beginText();
                content.setFont(fontRegular, 9);
                content.newLineAtOffset(margin + 280, y);
                content.showText(docStr);
                content.endText();

                // Table Header
                y -= 20;
                content.setLineWidth(0.5f);
                content.moveTo(margin, y);
                content.lineTo(margin + width, y);
                content.stroke();

                y -= 12;
                content.beginText();
                content.setFont(fontBold, 8);
                content.newLineAtOffset(margin, y);
                content.showText("Item Description");
                content.newLineAtOffset(180, 0);
                content.showText("Batch");
                content.newLineAtOffset(70, 0);
                content.showText("Exp");
                content.newLineAtOffset(50, 0);
                content.showText("Qty");
                content.newLineAtOffset(40, 0);
                content.showText("Rate");
                content.newLineAtOffset(50, 0);
                content.showText("GST%");
                content.newLineAtOffset(50, 0);
                content.showText("Amount (Rs)");
                content.endText();

                y -= 6;
                content.moveTo(margin, y);
                content.lineTo(margin + width, y);
                content.stroke();

                // Table Items
                for (SaleItem item : sale.getItems()) {
                    y -= 14;
                    if (y < 120) break; // Keep within single page for counter billing

                    String name = item.getProduct() != null ? item.getProduct().getName() : "Item";
                    if (name.length() > 30) name = name.substring(0, 28) + "..";
                    String batch = item.getBatch() != null ? item.getBatch().getBatchNumber() : "-";
                    String exp = (item.getBatch() != null && item.getBatch().getExpiryDate() != null)
                        ? item.getBatch().getExpiryDate().format(EXP_FMT) : "-";

                    content.beginText();
                    content.setFont(fontRegular, 8);
                    content.newLineAtOffset(margin, y);
                    content.showText(name);
                    content.newLineAtOffset(180, 0);
                    content.showText(batch);
                    content.newLineAtOffset(70, 0);
                    content.showText(exp);
                    content.newLineAtOffset(50, 0);
                    content.showText(String.valueOf(item.getQuantity()));
                    content.newLineAtOffset(40, 0);
                    content.showText(String.format("%.2f", item.getUnitPrice()));
                    content.newLineAtOffset(50, 0);
                    content.showText(String.format("%.1f%%", item.getGstRate()));
                    content.newLineAtOffset(50, 0);
                    content.showText(String.format("%.2f", item.getTotalAmount()));
                    content.endText();
                }

                // Totals
                y -= 20;
                content.moveTo(margin, y);
                content.lineTo(margin + width, y);
                content.stroke();

                y -= 14;
                content.beginText();
                content.setFont(fontRegular, 8);
                content.newLineAtOffset(margin + 300, y);
                content.showText("Subtotal:  Rs. " + String.format("%.2f", sale.getSubtotal()));
                content.endText();

                y -= 12;
                content.beginText();
                content.setFont(fontRegular, 8);
                content.newLineAtOffset(margin + 300, y);
                content.showText("CGST:      Rs. " + String.format("%.2f", sale.getCgst()));
                content.endText();

                y -= 12;
                content.beginText();
                content.setFont(fontRegular, 8);
                content.newLineAtOffset(margin + 300, y);
                content.showText("SGST:      Rs. " + String.format("%.2f", sale.getSgst()));
                content.endText();

                if (sale.getIgst() != null && sale.getIgst().compareTo(java.math.BigDecimal.ZERO) > 0) {
                    y -= 12;
                    content.beginText();
                    content.setFont(fontRegular, 8);
                    content.newLineAtOffset(margin + 300, y);
                    content.showText("IGST:      Rs. " + String.format("%.2f", sale.getIgst()));
                    content.endText();
                }

                y -= 16;
                content.beginText();
                content.setFont(fontBold, 11);
                content.newLineAtOffset(margin + 300, y);
                content.showText("NET TOTAL: Rs. " + String.format("%.2f", sale.getTotalAmount()));
                content.endText();

                // Terms and Signature
                y -= 30;
                content.beginText();
                content.setFont(fontRegular, 7);
                content.newLineAtOffset(margin, y);
                content.showText("Medicines sold cannot be returned after 48 hours without bill. Keep in a cool, dry place.");
                content.endText();

                content.beginText();
                content.setFont(fontBold, 8);
                content.newLineAtOffset(margin + 380, y);
                content.showText("For Shree Velammal Pharmacy");
                content.endText();

                y -= 25;
                content.beginText();
                content.setFont(fontRegular, 7);
                content.newLineAtOffset(margin + 380, y);
                content.showText("Authorized Pharmacist Signature");
                content.endText();
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        }
    }
}

