package com.matrixai.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "compliancereportexport", indexes = {
    @Index(name = "ComplianceReportExport_financialYearId_idx", columnList = "financialYearId"),
    @Index(name = "ComplianceReportExport_gstReturnPeriodId_idx", columnList = "gstReturnPeriodId"),
    @Index(name = "ComplianceReportExport_reportType_idx", columnList = "reportType"),
    @Index(name = "ComplianceReportExport_createdAt_idx", columnList = "createdAt")
})
public class ComplianceReportExport {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "financialYearId", nullable = false)
    private FinancialYear financialYear;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gstReturnPeriodId")
    private GstReturnPeriod gstReturnPeriod;

    @Column(name = "reportType", nullable = false)
    private String reportType; // "GSTR1_SUMMARY", "SCHEDULE_H1_REGISTER", "PROFIT_AND_LOSS", etc.

    @Column(name = "format", nullable = false)
    private String format; // "CSV", "JSON", "XLSX", "PDF"

    @Column(name = "dateFrom", nullable = false)
    private LocalDateTime dateFrom;

    @Column(name = "dateTo", nullable = false)
    private LocalDateTime dateTo;

    @Column(name = "recordCount", nullable = false)
    private int recordCount = 0;

    @Column(name = "fileReference", nullable = false)
    private String fileReference;

    @Column(name = "fileHash")
    private String fileHash; // SHA-256

    @Column(name = "fileSizeBytes", nullable = false)
    private int fileSizeBytes = 0;

    @Column(name = "generatedBy")
    private String generatedBy;

    @Column(name = "status", nullable = false)
    private String status = "GENERATED";

    @Column(name = "createdAt", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public ComplianceReportExport() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public FinancialYear getFinancialYear() { return financialYear; }
    public void setFinancialYear(FinancialYear financialYear) { this.financialYear = financialYear; }
    public GstReturnPeriod getGstReturnPeriod() { return gstReturnPeriod; }
    public void setGstReturnPeriod(GstReturnPeriod gstReturnPeriod) { this.gstReturnPeriod = gstReturnPeriod; }
    public String getReportType() { return reportType; }
    public void setReportType(String reportType) { this.reportType = reportType; }
    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }
    public LocalDateTime getDateFrom() { return dateFrom; }
    public void setDateFrom(LocalDateTime dateFrom) { this.dateFrom = dateFrom; }
    public LocalDateTime getDateTo() { return dateTo; }
    public void setDateTo(LocalDateTime dateTo) { this.dateTo = dateTo; }
    public int getRecordCount() { return recordCount; }
    public void setRecordCount(int recordCount) { this.recordCount = recordCount; }
    public String getFileReference() { return fileReference; }
    public void setFileReference(String fileReference) { this.fileReference = fileReference; }
    public String getFileHash() { return fileHash; }
    public void setFileHash(String fileHash) { this.fileHash = fileHash; }
    public int getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(int fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }
    public String getGeneratedBy() { return generatedBy; }
    public void setGeneratedBy(String generatedBy) { this.generatedBy = generatedBy; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

