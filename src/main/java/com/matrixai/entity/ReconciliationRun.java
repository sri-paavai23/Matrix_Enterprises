package com.matrixai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "reconciliationrun", indexes = {
    @Index(name = "ReconciliationRun_financialYearId_idx", columnList = "financialYearId"),
    @Index(name = "ReconciliationRun_gstReturnPeriodId_idx", columnList = "gstReturnPeriodId")
}, uniqueConstraints = {
    @UniqueConstraint(name = "ReconciliationRun_unique_hash", columnNames = {"financialYearId", "runType", "sourceFileHash"})
})
public class ReconciliationRun {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "financialYearId", nullable = false)
    private FinancialYear financialYear;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gstReturnPeriodId")
    private GstReturnPeriod gstReturnPeriod;

    @Column(name = "runType", nullable = false)
    private String runType; // "GSTR2B_PURCHASE_RECON", etc.

    @Column(name = "status", nullable = false)
    private String status = "COMPLETED";

    @Column(name = "sourceFileName")
    private String sourceFileName;

    @Column(name = "sourceFileHash")
    private String sourceFileHash;

    @Column(name = "totalRecords", nullable = false)
    private int totalRecords = 0;

    @Column(name = "matchedRecords", nullable = false)
    private int matchedRecords = 0;

    @Column(name = "mismatchedRecords", nullable = false)
    private int mismatchedRecords = 0;

    @Column(name = "missingInBooks", nullable = false)
    private int missingInBooks = 0;

    @Column(name = "missingInPortal", nullable = false)
    private int missingInPortal = 0;

    @Column(name = "totalBookTaxable", precision = 14, scale = 2, nullable = false)
    private BigDecimal totalBookTaxable = BigDecimal.ZERO;

    @Column(name = "totalPortalTaxable", precision = 14, scale = 2, nullable = false)
    private BigDecimal totalPortalTaxable = BigDecimal.ZERO;

    @Column(name = "totalTaxDifference", precision = 14, scale = 2, nullable = false)
    private BigDecimal totalTaxDifference = BigDecimal.ZERO;

    @Column(name = "executedBy")
    private String executedBy;

    @Column(name = "createdAt", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "reconciliationRun", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ReconciliationItem> items = new ArrayList<>();

    public ReconciliationRun() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public FinancialYear getFinancialYear() { return financialYear; }
    public void setFinancialYear(FinancialYear financialYear) { this.financialYear = financialYear; }
    public GstReturnPeriod getGstReturnPeriod() { return gstReturnPeriod; }
    public void setGstReturnPeriod(GstReturnPeriod gstReturnPeriod) { this.gstReturnPeriod = gstReturnPeriod; }
    public String getRunType() { return runType; }
    public void setRunType(String runType) { this.runType = runType; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getSourceFileName() { return sourceFileName; }
    public void setSourceFileName(String sourceFileName) { this.sourceFileName = sourceFileName; }
    public String getSourceFileHash() { return sourceFileHash; }
    public void setSourceFileHash(String sourceFileHash) { this.sourceFileHash = sourceFileHash; }
    public int getTotalRecords() { return totalRecords; }
    public void setTotalRecords(int totalRecords) { this.totalRecords = totalRecords; }
    public int getMatchedRecords() { return matchedRecords; }
    public void setMatchedRecords(int matchedRecords) { this.matchedRecords = matchedRecords; }
    public int getMismatchedRecords() { return mismatchedRecords; }
    public void setMismatchedRecords(int mismatchedRecords) { this.mismatchedRecords = mismatchedRecords; }
    public int getMissingInBooks() { return missingInBooks; }
    public void setMissingInBooks(int missingInBooks) { this.missingInBooks = missingInBooks; }
    public int getMissingInPortal() { return missingInPortal; }
    public void setMissingInPortal(int missingInPortal) { this.missingInPortal = missingInPortal; }
    public BigDecimal getTotalBookTaxable() { return totalBookTaxable; }
    public void setTotalBookTaxable(BigDecimal totalBookTaxable) { this.totalBookTaxable = totalBookTaxable; }
    public BigDecimal getTotalPortalTaxable() { return totalPortalTaxable; }
    public void setTotalPortalTaxable(BigDecimal totalPortalTaxable) { this.totalPortalTaxable = totalPortalTaxable; }
    public BigDecimal getTotalTaxDifference() { return totalTaxDifference; }
    public void setTotalTaxDifference(BigDecimal totalTaxDifference) { this.totalTaxDifference = totalTaxDifference; }
    public String getExecutedBy() { return executedBy; }
    public void setExecutedBy(String executedBy) { this.executedBy = executedBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<ReconciliationItem> getItems() { return items; }
    public void setItems(List<ReconciliationItem> items) { this.items = items; }
}

