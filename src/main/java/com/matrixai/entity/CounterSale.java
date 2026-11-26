package com.matrixai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "counter_sales", indexes = {
    @Index(name = "CounterSales_financialYearId_idx", columnList = "financialYearId"),
    @Index(name = "CounterSales_createdAt_idx", columnList = "createdAt")
})
public class CounterSale {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @Column(name = "receiptNumber", length = 191, nullable = false, unique = true)
    private String receiptNumber;

    @Column(name = "customerName", length = 191)
    private String customerName = "Walk-in Customer";

    @Column(name = "customerPhone", length = 191)
    private String customerPhone;

    @Column(name = "totalAmount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "totalTax", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalTax = BigDecimal.ZERO;

    @Column(name = "totalProfit", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalProfit = BigDecimal.ZERO;

    @Column(name = "paymentMode", nullable = false)
    private String paymentMode = "CASH";

    @Column(name = "roundOff", nullable = false, precision = 12, scale = 2)
    private BigDecimal roundOff = BigDecimal.ZERO;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "financialYearId", nullable = false)
    private FinancialYear financialYear;

    @Column(name = "createdAt", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "counterSale", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<CounterSaleItem> items = new ArrayList<>();

    public CounterSale() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getReceiptNumber() { return receiptNumber; }
    public void setReceiptNumber(String receiptNumber) { this.receiptNumber = receiptNumber; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }

    public BigDecimal getTotalAmount() { return totalAmount != null ? totalAmount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount != null ? totalAmount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }

    public BigDecimal getTotalTax() { return totalTax != null ? totalTax.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setTotalTax(BigDecimal totalTax) { this.totalTax = totalTax != null ? totalTax.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }

    public BigDecimal getTotalProfit() { return totalProfit != null ? totalProfit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setTotalProfit(BigDecimal totalProfit) { this.totalProfit = totalProfit != null ? totalProfit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }

    public String getPaymentMode() { return paymentMode; }
    public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }

    public BigDecimal getRoundOff() { return roundOff != null ? roundOff.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setRoundOff(BigDecimal roundOff) { this.roundOff = roundOff != null ? roundOff.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }

    public FinancialYear getFinancialYear() { return financialYear; }
    public void setFinancialYear(FinancialYear financialYear) { this.financialYear = financialYear; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public List<CounterSaleItem> getItems() { return items; }
    public void setItems(List<CounterSaleItem> items) { this.items = items; }
}
