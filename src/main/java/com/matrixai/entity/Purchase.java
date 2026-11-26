package com.matrixai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "purchase", indexes = {
    @Index(name = "Purchase_vendorId_idx", columnList = "vendorId"),
    @Index(name = "Purchase_financialYearId_idx", columnList = "financialYearId"),
    @Index(name = "idx_purchase_vendor_inv_fy", columnList = "vendorId, invoiceNumber, financialYearId")
})
public class Purchase {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "vendorId", nullable = false)
    private Vendor vendor;

    @Column(name = "invoiceNumber", length = 191, nullable = false)
    private String invoiceNumber;

    @Column(name = "totalAmount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "status", nullable = false)
    private String status = "Received";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "financialYearId", nullable = false)
    private FinancialYear financialYear;

    @Column(name = "date", nullable = false)
    private LocalDateTime date = LocalDateTime.now();

    @OneToMany(mappedBy = "purchase", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<PurchaseItem> items = new ArrayList<>();

    public Purchase() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Vendor getVendor() { return vendor; }
    public void setVendor(Vendor vendor) { this.vendor = vendor; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }

    public BigDecimal getTotalAmount() { return totalAmount != null ? totalAmount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount != null ? totalAmount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setTotalAmount(double totalAmount) { setTotalAmount(BigDecimal.valueOf(totalAmount)); }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public FinancialYear getFinancialYear() { return financialYear; }
    public void setFinancialYear(FinancialYear financialYear) { this.financialYear = financialYear; }
    public LocalDateTime getDate() { return date; }
    public void setDate(LocalDateTime date) { this.date = date; }
    public List<PurchaseItem> getItems() { return items; }
    public void setItems(List<PurchaseItem> items) { this.items = items; }

    // Bridge methods
    public LocalDate getInvoiceDate() { return date != null ? date.toLocalDate() : LocalDate.now(); }
    public BigDecimal getSubtotal() {
        return getTotalAmount().divide(new BigDecimal("1.12"), 2, RoundingMode.HALF_UP);
    }
    public BigDecimal getCgst() {
        BigDecimal tax = getTotalAmount().subtract(getSubtotal()).max(BigDecimal.ZERO);
        return tax.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
    }
    public BigDecimal getSgst() { return getCgst(); }
    public BigDecimal getIgst() { return BigDecimal.ZERO; }
    public BigDecimal getTaxableAmount() { return getSubtotal(); }
    public BigDecimal getTotalTax() { return getTotalAmount().subtract(getSubtotal()).max(BigDecimal.ZERO); }
}
