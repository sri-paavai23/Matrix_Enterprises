package com.matrixai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "journalline", indexes = {
    @Index(name = "JournalLine_journalEntryId_idx", columnList = "journalEntryId"),
    @Index(name = "JournalLine_ledgerId_idx", columnList = "ledgerId")
})
public class JournalLine {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "journalEntryId", nullable = false)
    private JournalEntry journalEntry;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "ledgerId", nullable = false)
    private Ledger ledger;

    @Column(name = "debit", nullable = false, precision = 12, scale = 2)
    private BigDecimal debit = BigDecimal.ZERO;

    @Column(name = "credit", nullable = false, precision = 12, scale = 2)
    private BigDecimal credit = BigDecimal.ZERO;

    public JournalLine() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public JournalEntry getJournalEntry() { return journalEntry; }
    public void setJournalEntry(JournalEntry journalEntry) { this.journalEntry = journalEntry; }
    public Ledger getLedger() { return ledger; }
    public void setLedger(Ledger ledger) { this.ledger = ledger; }

    public BigDecimal getDebit() { return debit != null ? debit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setDebit(BigDecimal debit) { this.debit = debit != null ? debit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setDebit(double debit) { setDebit(BigDecimal.valueOf(debit)); }

    public BigDecimal getCredit() { return credit != null ? credit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setCredit(BigDecimal credit) { this.credit = credit != null ? credit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setCredit(double credit) { setCredit(BigDecimal.valueOf(credit)); }

    // Bridge methods
    public BigDecimal getDebitBigDecimal() { return getDebit(); }
    public BigDecimal getCreditBigDecimal() { return getCredit(); }
}
