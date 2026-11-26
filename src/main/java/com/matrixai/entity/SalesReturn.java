package com.matrixai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Entity
@Table(name = "salesreturn", indexes = {
    @Index(name = "SalesReturn_originalSaleId_idx", columnList = "originalSaleId")
})
public class SalesReturn {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "originalSaleId", nullable = false)
    private Sale originalSale;

    @Column(name = "refundAmount", nullable = false, precision = 12, scale = 2)
    private BigDecimal refundAmount = BigDecimal.ZERO;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "date", nullable = false)
    private LocalDateTime date = LocalDateTime.now();

    public SalesReturn() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Sale getOriginalSale() { return originalSale; }
    public void setOriginalSale(Sale originalSale) { this.originalSale = originalSale; }

    public BigDecimal getRefundAmount() { return refundAmount != null ? refundAmount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setRefundAmount(BigDecimal refundAmount) { this.refundAmount = refundAmount != null ? refundAmount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setRefundAmount(double refundAmount) { setRefundAmount(BigDecimal.valueOf(refundAmount)); }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public LocalDateTime getDate() { return date; }
    public void setDate(LocalDateTime date) { this.date = date; }
    public LocalDateTime getCreatedAt() { return date; }

    // Bridge methods
    public String getCreditNoteNumber() { return "CN-" + id.substring(Math.max(0, id.length() - 8)).toUpperCase(); }
}
