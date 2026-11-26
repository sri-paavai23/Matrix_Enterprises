package com.matrixai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "sale", indexes = {
    @Index(name = "Sale_customerId_idx", columnList = "customerId"),
    @Index(name = "Sale_doctorId_idx", columnList = "doctorId"),
    @Index(name = "Sale_financialYearId_idx", columnList = "financialYearId")
})
public class Sale {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @Column(name = "invoiceNumber", length = 191, nullable = false, unique = true)
    private String invoiceNumber;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "customerId")
    private Customer customer;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "doctorId")
    private Doctor doctor;

    @Column(name = "totalAmount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "totalProfit", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalProfit = BigDecimal.ZERO;

    @Column(name = "totalTax", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalTax = BigDecimal.ZERO;

    @Column(name = "paymentMode", nullable = false)
    private String paymentMode = "CASH";

    @Column(name = "roundOff", nullable = false, precision = 12, scale = 2)
    private BigDecimal roundOff = BigDecimal.ZERO;

    @Column(name = "source", nullable = false)
    private String source = "POS";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "financialYearId", nullable = false)
    private FinancialYear financialYear;

    @Column(name = "createdAt", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<SaleItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "originalSale", fetch = FetchType.LAZY)
    private List<SalesReturn> returns = new ArrayList<>();

    public Sale() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }
    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    public Doctor getDoctor() { return doctor; }
    public void setDoctor(Doctor doctor) { this.doctor = doctor; }

    public BigDecimal getTotalAmount() { return totalAmount != null ? totalAmount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount != null ? totalAmount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setTotalAmount(double totalAmount) { setTotalAmount(BigDecimal.valueOf(totalAmount)); }

    public BigDecimal getTotalProfit() { return totalProfit != null ? totalProfit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setTotalProfit(BigDecimal totalProfit) { this.totalProfit = totalProfit != null ? totalProfit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setTotalProfit(double totalProfit) { setTotalProfit(BigDecimal.valueOf(totalProfit)); }

    public BigDecimal getTotalTax() { return totalTax != null ? totalTax.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setTotalTax(BigDecimal totalTax) { this.totalTax = totalTax != null ? totalTax.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setTotalTax(double totalTax) { setTotalTax(BigDecimal.valueOf(totalTax)); }

    public String getPaymentMode() { return paymentMode; }
    public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }

    public BigDecimal getRoundOff() { return roundOff != null ? roundOff.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setRoundOff(BigDecimal roundOff) { this.roundOff = roundOff != null ? roundOff.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setRoundOff(double roundOff) { setRoundOff(BigDecimal.valueOf(roundOff)); }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public FinancialYear getFinancialYear() { return financialYear; }
    public void setFinancialYear(FinancialYear financialYear) { this.financialYear = financialYear; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<SaleItem> getItems() { return items; }
    public void setItems(List<SaleItem> items) { this.items = items; }
    public List<SalesReturn> getReturns() { return returns; }
    public void setReturns(List<SalesReturn> returns) { this.returns = returns; }

    // Bridge methods
    public String getStatus() { return "COMPLETED"; }
    public BigDecimal getSubtotal() {
        BigDecimal amt = getTotalAmount();
        BigDecimal tax = getTotalTax();
        return amt.subtract(tax).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }
    public BigDecimal getCgst() {
        return getTotalTax().divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
    }
    public BigDecimal getSgst() {
        return getCgst();
    }
    public BigDecimal getIgst() {
        return BigDecimal.ZERO;
    }
    public BigDecimal getTotalAmountBigDecimal() { return getTotalAmount(); }
    public BigDecimal getRoundOffBigDecimal() { return getRoundOff(); }
    public String getPaymentMethod() { return paymentMode != null ? paymentMode : "CASH"; }
    public String getPaymentStatus() { return "PAID"; }
    public String getPrescriptionDoctorName() { return doctor != null ? doctor.getName() : null; }
    public String getPrescriptionDoctorRegNo() { return doctor != null ? doctor.getRegistrationNumber() : null; }
}
