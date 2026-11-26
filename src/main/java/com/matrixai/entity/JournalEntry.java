package com.matrixai.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "journalentry", indexes = {
    @Index(name = "JournalEntry_financialYearId_idx", columnList = "financialYearId"),
    @Index(name = "JournalEntry_voucherNumber_key", columnList = "voucherNumber", unique = true)
})
public class JournalEntry {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @Column(name = "voucherNumber", length = 191, nullable = false, unique = true)
    private String voucherNumber;

    @Column(name = "voucherType", nullable = false)
    private String voucherType; // "Sales", "Purchase", "Sales Return", "Journal"

    @Column(name = "date", nullable = false)
    private LocalDateTime date = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "financialYearId", nullable = false)
    private FinancialYear financialYear;

    @Column(name = "narration")
    private String narration;

    @Column(name = "saleId", length = 191, unique = true)
    private String saleId;

    @Column(name = "purchaseId", length = 191, unique = true)
    private String purchaseId;

    @OneToMany(mappedBy = "journalEntry", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<JournalLine> lines = new ArrayList<>();

    public JournalEntry() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getVoucherNumber() { return voucherNumber; }
    public void setVoucherNumber(String voucherNumber) { this.voucherNumber = voucherNumber; }
    public String getVoucherType() { return voucherType; }
    public void setVoucherType(String voucherType) { this.voucherType = voucherType; }
    public LocalDateTime getDate() { return date; }
    public void setDate(LocalDateTime date) { this.date = date; }
    public FinancialYear getFinancialYear() { return financialYear; }
    public void setFinancialYear(FinancialYear financialYear) { this.financialYear = financialYear; }
    public String getNarration() { return narration; }
    public void setNarration(String narration) { this.narration = narration; }
    public String getSaleId() { return saleId; }
    public void setSaleId(String saleId) { this.saleId = saleId; }
    public String getPurchaseId() { return purchaseId; }
    public void setPurchaseId(String purchaseId) { this.purchaseId = purchaseId; }
    public List<JournalLine> getLines() { return lines; }
    public void setLines(List<JournalLine> lines) { this.lines = lines; }

    // Bridge methods
    public LocalDate getEntryDate() { return date != null ? date.toLocalDate() : LocalDate.now(); }
    public String getEntryNumber() { return voucherNumber; }
}
