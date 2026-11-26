package com.matrixai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "reconciliationitem", indexes = {
    @Index(name = "ReconciliationItem_runId_idx", columnList = "reconciliationRunId"),
    @Index(name = "ReconciliationItem_invoiceNumber_idx", columnList = "invoiceNumber"),
    @Index(name = "ReconciliationItem_matchStatus_idx", columnList = "matchStatus")
})
public class ReconciliationItem {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reconciliationRunId", nullable = false)
    private ReconciliationRun reconciliationRun;

    @Column(name = "invoiceNumber", nullable = false)
    private String invoiceNumber;

    @Column(name = "invoiceDate")
    private LocalDateTime invoiceDate;

    @Column(name = "counterpartyGstin")
    private String counterpartyGstin;

    @Column(name = "counterpartyName")
    private String counterpartyName;

    @Column(name = "matchStatus", nullable = false)
    private String matchStatus; // "MATCHED", "MISMATCHED_AMOUNT", "MISMATCHED_TAX", "MISSING_IN_BOOKS", "MISSING_IN_PORTAL"

    @Column(name = "bookTaxableAmount", precision = 14, scale = 2, nullable = false)
    private BigDecimal bookTaxableAmount = BigDecimal.ZERO;

    @Column(name = "portalTaxableAmount", precision = 14, scale = 2, nullable = false)
    private BigDecimal portalTaxableAmount = BigDecimal.ZERO;

    @Column(name = "bookTaxAmount", precision = 14, scale = 2, nullable = false)
    private BigDecimal bookTaxAmount = BigDecimal.ZERO;

    @Column(name = "portalTaxAmount", precision = 14, scale = 2, nullable = false)
    private BigDecimal portalTaxAmount = BigDecimal.ZERO;

    @Column(name = "discrepancyReason")
    private String discrepancyReason;

    @Column(name = "resolutionStatus", nullable = false)
    private String resolutionStatus = "PENDING";

    @Column(name = "resolvedAt")
    private LocalDateTime resolvedAt;

    @Column(name = "resolvedBy")
    private String resolvedBy;

    public ReconciliationItem() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public ReconciliationRun getReconciliationRun() { return reconciliationRun; }
    public void setReconciliationRun(ReconciliationRun reconciliationRun) { this.reconciliationRun = reconciliationRun; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }
    public LocalDateTime getInvoiceDate() { return invoiceDate; }
    public void setInvoiceDate(LocalDateTime invoiceDate) { this.invoiceDate = invoiceDate; }
    public String getCounterpartyGstin() { return counterpartyGstin; }
    public void setCounterpartyGstin(String counterpartyGstin) { this.counterpartyGstin = counterpartyGstin; }
    public String getCounterpartyName() { return counterpartyName; }
    public void setCounterpartyName(String counterpartyName) { this.counterpartyName = counterpartyName; }
    public String getMatchStatus() { return matchStatus; }
    public void setMatchStatus(String matchStatus) { this.matchStatus = matchStatus; }
    public BigDecimal getBookTaxableAmount() { return bookTaxableAmount; }
    public void setBookTaxableAmount(BigDecimal bookTaxableAmount) { this.bookTaxableAmount = bookTaxableAmount; }
    public BigDecimal getPortalTaxableAmount() { return portalTaxableAmount; }
    public void setPortalTaxableAmount(BigDecimal portalTaxableAmount) { this.portalTaxableAmount = portalTaxableAmount; }
    public BigDecimal getBookTaxAmount() { return bookTaxAmount; }
    public void setBookTaxAmount(BigDecimal bookTaxAmount) { this.bookTaxAmount = bookTaxAmount; }
    public BigDecimal getPortalTaxAmount() { return portalTaxAmount; }
    public void setPortalTaxAmount(BigDecimal portalTaxAmount) { this.portalTaxAmount = portalTaxAmount; }
    public String getDiscrepancyReason() { return discrepancyReason; }
    public void setDiscrepancyReason(String discrepancyReason) { this.discrepancyReason = discrepancyReason; }
    public String getResolutionStatus() { return resolutionStatus; }
    public void setResolutionStatus(String resolutionStatus) { this.resolutionStatus = resolutionStatus; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
    public String getResolvedBy() { return resolvedBy; }
    public void setResolvedBy(String resolvedBy) { this.resolvedBy = resolvedBy; }
}

