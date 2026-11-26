package com.matrixai.service;

import com.matrixai.entity.*;
import com.matrixai.repository.SaleItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class ScheduleH1Service {

    private final SaleItemRepository saleItemRepository;

    public ScheduleH1Service(SaleItemRepository saleItemRepository) {
        this.saleItemRepository = saleItemRepository;
    }

    public List<ScheduleH1Entry> getInspectionRegister(LocalDateTime fromDate, LocalDateTime toDate) {
        List<SaleItem> items = saleItemRepository.findAll().stream()
            .filter(item -> item.getProduct() != null && item.getProduct().isScheduleH1())
            .filter(item -> item.getSale() != null && !"CANCELLED".equalsIgnoreCase(item.getSale().getStatus()))
            .filter(item -> {
                LocalDateTime dt = item.getSale().getCreatedAt();
                return dt != null && !dt.isBefore(fromDate) && !dt.isAfter(toDate);
            })
            .sorted(Comparator.comparing((SaleItem item) -> item.getSale().getCreatedAt()).reversed())
            .toList();

        List<ScheduleH1Entry> register = new ArrayList<>();
        int serial = 1;
        for (SaleItem item : items) {
            Sale sale = item.getSale();
            Doctor doctor = sale.getDoctor();
            Customer customer = sale.getCustomer();

            String patientName = customer != null ? customer.getName() : "Counter Walk-in";
            String patientAddress = customer != null && customer.getAddress() != null ? customer.getAddress() : "Local";
            String doctorName = doctor != null ? doctor.getName() : (sale.getPrescriptionDoctorName() != null ? sale.getPrescriptionDoctorName() : "RMP Prescribed");
            String doctorRegNo = doctor != null ? doctor.getRegistrationNumber() : (sale.getPrescriptionDoctorRegNo() != null ? sale.getPrescriptionDoctorRegNo() : "N/A");

            register.add(new ScheduleH1Entry(
                serial++,
                sale.getCreatedAt(),
                sale.getInvoiceNumber(),
                patientName,
                patientAddress,
                doctorName,
                doctorRegNo,
                item.getProduct().getName(),
                item.getProduct().getManufacturer() != null ? item.getProduct().getManufacturer() : "N/A",
                item.getBatch() != null ? item.getBatch().getBatchNumber() : "N/A",
                item.getBatch() != null ? item.getBatch().getExpiryDateLocalDate() : null,
                item.getQuantity(),
                item.getUnitPrice() != null ? item.getUnitPrice() : java.math.BigDecimal.ZERO,
                item.getTotalAmount()
            ));
        }

        return register;
    }

    public static class ScheduleH1Entry {
        public final int serialNo;
        public final LocalDateTime date;
        public final String invoiceNumber;
        public final String patientName;
        public final String patientAddress;
        public final String doctorName;
        public final String doctorRegNo;
        public final String drugName;
        public final String manufacturer;
        public final String batchNumber;
        public final java.time.LocalDate expiryDate;
        public final int quantity;
        public final java.math.BigDecimal rate;
        public final java.math.BigDecimal total;

        public ScheduleH1Entry(int serialNo, LocalDateTime date, String invoiceNumber,
                               String patientName, String patientAddress, String doctorName,
                               String doctorRegNo, String drugName, String manufacturer,
                               String batchNumber, java.time.LocalDate expiryDate,
                               int quantity, java.math.BigDecimal rate, java.math.BigDecimal total) {
            this.serialNo = serialNo;
            this.date = date;
            this.invoiceNumber = invoiceNumber;
            this.patientName = patientName;
            this.patientAddress = patientAddress;
            this.doctorName = doctorName;
            this.doctorRegNo = doctorRegNo;
            this.drugName = drugName;
            this.manufacturer = manufacturer;
            this.batchNumber = batchNumber;
            this.expiryDate = expiryDate;
            this.quantity = quantity;
            this.rate = rate;
            this.total = total;
        }

        public int getSerialNo() { return serialNo; }
        public LocalDateTime getDate() { return date; }
        public String getInvoiceNumber() { return invoiceNumber; }
        public String getPatientName() { return patientName; }
        public String getPatientAddress() { return patientAddress; }
        public String getDoctorName() { return doctorName; }
        public String getDoctorRegNo() { return doctorRegNo; }
        public String getDrugName() { return drugName; }
        public String getManufacturer() { return manufacturer; }
        public String getBatchNumber() { return batchNumber; }
        public java.time.LocalDate getExpiryDate() { return expiryDate; }
        public int getQuantity() { return quantity; }
        public java.math.BigDecimal getRate() { return rate; }
        public java.math.BigDecimal getTotal() { return total; }
    }
}
