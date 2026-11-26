package com.matrixai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "gstreturnperiod", indexes = {
    @Index(name = "GstReturnPeriod_financialYearId_idx", columnList = "financialYearId"),
    @Index(name = "GstReturnPeriod_type_status_idx", columnList = "returnType, status")
}, uniqueConstraints = {
    @UniqueConstraint(name = "GstReturnPeriod_unique_period", columnNames = {"financialYearId", "returnType", "periodYear", "periodMonth"})
})
public class GstReturnPeriod {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "financialYearId", nullable = false)
    private FinancialYear financialYear;

    @Column(name = "returnType", nullable = false)
    private String returnType; // "GSTR1", "GSTR3B", "GSTR9"

    @Column(name = "periodMonth", nullable = false)
    private int periodMonth;

    @Column(name = "periodYear", nullable = false)
    private int periodYear;

    @Column(name = "status", nullable = false)
    private String status = "DRAFT"; // "DRAFT", "FILED", "LOCKED"

    @Column(name = "filingDate")
    private LocalDateTime filingDate;

    @Column(name = "arnNumber")
    private String arnNumber;

    @Column(name = "totalTaxableAmount", precision = 14, scale = 2, nullable = false)
    private BigDecimal totalTaxableAmount = BigDecimal.ZERO;

    @Column(name = "totalCgst", precision = 14, scale = 2, nullable = false)
    private BigDecimal totalCgst = BigDecimal.ZERO;

    @Column(name = "totalSgst", precision = 14, scale = 2, nullable = false)
    private BigDecimal totalSgst = BigDecimal.ZERO;

    @Column(name = "totalIgst", precision = 14, scale = 2, nullable = false)
    private BigDecimal totalIgst = BigDecimal.ZERO;

    @Column(name = "totalCess", precision = 14, scale = 2, nullable = false)
    private BigDecimal totalCess = BigDecimal.ZERO;

    @Column(name = "itcClaimed", precision = 14, scale = 2, nullable = false)
    private BigDecimal itcClaimed = BigDecimal.ZERO;

    @Lob
    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "createdAt", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updatedAt", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public GstReturnPeriod() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public FinancialYear getFinancialYear() { return financialYear; }
    public void setFinancialYear(FinancialYear financialYear) { this.financialYear = financialYear; }
    public String getReturnType() { return returnType; }
    public void setReturnType(String returnType) { this.returnType = returnType; }
    public int getPeriodMonth() { return periodMonth; }
    public void setPeriodMonth(int periodMonth) { this.periodMonth = periodMonth; }
    public int getPeriodYear() { return periodYear; }
    public void setPeriodYear(int periodYear) { this.periodYear = periodYear; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getFilingDate() { return filingDate; }
    public void setFilingDate(LocalDateTime filingDate) { this.filingDate = filingDate; }
    public String getArnNumber() { return arnNumber; }
    public void setArnNumber(String arnNumber) { this.arnNumber = arnNumber; }
    public BigDecimal getTotalTaxableAmount() { return totalTaxableAmount; }
    public void setTotalTaxableAmount(BigDecimal totalTaxableAmount) { this.totalTaxableAmount = totalTaxableAmount; }
    public BigDecimal getTotalCgst() { return totalCgst; }
    public void setTotalCgst(BigDecimal totalCgst) { this.totalCgst = totalCgst; }
    public BigDecimal getTotalSgst() { return totalSgst; }
    public void setTotalSgst(BigDecimal totalSgst) { this.totalSgst = totalSgst; }
    public BigDecimal getTotalIgst() { return totalIgst; }
    public void setTotalIgst(BigDecimal totalIgst) { this.totalIgst = totalIgst; }
    public BigDecimal getTotalCess() { return totalCess; }
    public void setTotalCess(BigDecimal totalCess) { this.totalCess = totalCess; }
    public BigDecimal getItcClaimed() { return itcClaimed; }
    public void setItcClaimed(BigDecimal itcClaimed) { this.itcClaimed = itcClaimed; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

