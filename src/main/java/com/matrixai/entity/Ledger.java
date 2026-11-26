package com.matrixai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ledger", indexes = {
    @Index(name = "Ledger_groupId_idx", columnList = "groupId"),
    @Index(name = "Ledger_financialYearId_idx", columnList = "financialYearId")
})
public class Ledger {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "groupId", nullable = false)
    private AccountGroup accountGroup;

    @Column(name = "name", nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "financialYearId", nullable = false)
    private FinancialYear financialYear;

    @Column(name = "openingBalance", nullable = false, precision = 12, scale = 2)
    private BigDecimal openingBalance = BigDecimal.ZERO;

    @Column(name = "balanceType", nullable = false)
    private String balanceType; // "Dr" or "Cr"

    @Column(name = "currentBalance", nullable = false, precision = 12, scale = 2)
    private BigDecimal currentBalance = BigDecimal.ZERO;

    @OneToMany(mappedBy = "ledger", fetch = FetchType.LAZY)
    private List<JournalLine> journalLines = new ArrayList<>();

    public Ledger() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public AccountGroup getAccountGroup() { return accountGroup; }
    public void setAccountGroup(AccountGroup accountGroup) { this.accountGroup = accountGroup; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public FinancialYear getFinancialYear() { return financialYear; }
    public void setFinancialYear(FinancialYear financialYear) { this.financialYear = financialYear; }

    public BigDecimal getOpeningBalance() { return openingBalance != null ? openingBalance.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setOpeningBalance(BigDecimal openingBalance) { this.openingBalance = openingBalance != null ? openingBalance.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setOpeningBalance(double openingBalance) { setOpeningBalance(BigDecimal.valueOf(openingBalance)); }

    public String getBalanceType() { return balanceType; }
    public void setBalanceType(String balanceType) { this.balanceType = balanceType; }

    public BigDecimal getCurrentBalance() { return currentBalance != null ? currentBalance.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setCurrentBalance(BigDecimal currentBalance) { this.currentBalance = currentBalance != null ? currentBalance.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setCurrentBalance(double currentBalance) { setCurrentBalance(BigDecimal.valueOf(currentBalance)); }

    public List<JournalLine> getJournalLines() { return journalLines; }
    public void setJournalLines(List<JournalLine> journalLines) { this.journalLines = journalLines; }

    // Bridge methods
    public String getCode() { return id; }
}
