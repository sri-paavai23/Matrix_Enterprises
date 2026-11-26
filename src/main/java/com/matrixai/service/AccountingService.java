package com.matrixai.service;

import com.matrixai.entity.*;
import com.matrixai.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class AccountingService {

    private final LedgerRepository ledgerRepository;
    private final JournalEntryRepository journalEntryRepository;
    private final JournalLineRepository journalLineRepository;
    private final FinancialYearRepository financialYearRepository;
    private final AuditLogRepository auditLogRepository;
    private final BatchRepository batchRepository;

    @Autowired(required = false)
    private com.matrixai.security.UserSession userSession;

    private void checkAdminAccess() {
        if (userSession != null && userSession.isStaff()) {
            throw new SecurityException("ACCESS DENIED: Staff role is not authorized to access accounting or general ledger data.");
        }
    }

    public AccountingService(LedgerRepository ledgerRepository,
                             JournalEntryRepository journalEntryRepository,
                             JournalLineRepository journalLineRepository,
                             FinancialYearRepository financialYearRepository,
                             AuditLogRepository auditLogRepository) {
        this(ledgerRepository, journalEntryRepository, journalLineRepository, financialYearRepository, auditLogRepository, null);
    }

    @Autowired
    public AccountingService(LedgerRepository ledgerRepository,
                             JournalEntryRepository journalEntryRepository,
                             JournalLineRepository journalLineRepository,
                             FinancialYearRepository financialYearRepository,
                             AuditLogRepository auditLogRepository,
                             @Autowired(required = false) BatchRepository batchRepository) {
        this.ledgerRepository = ledgerRepository;
        this.journalEntryRepository = journalEntryRepository;
        this.journalLineRepository = journalLineRepository;
        this.financialYearRepository = financialYearRepository;
        this.auditLogRepository = auditLogRepository;
        this.batchRepository = batchRepository;
    }

    public List<Ledger> getAllLedgers() {
        return ledgerRepository.findAll();
    }

    public List<JournalEntry> getJournalEntries(LocalDate startDate, LocalDate endDate) {
        return journalEntryRepository.findAll().stream()
            .filter(e -> {
                LocalDate d = e.getEntryDate();
                return d != null && !d.isBefore(startDate) && !d.isAfter(endDate);
            })
            .sorted(Comparator.comparing(JournalEntry::getEntryDate).reversed())
            .toList();
    }

    /**
     * Ledger Account Statement with running balance
     */
    public LedgerStatement getLedgerStatement(String ledgerId, LocalDate fromDate, LocalDate toDate) {
        Ledger ledger = ledgerRepository.findById(ledgerId)
            .orElseThrow(() -> new IllegalArgumentException("Ledger not found: " + ledgerId));

        List<JournalLine> allLines = journalLineRepository.findAll().stream()
            .filter(l -> l.getLedger() != null && ledgerId.equals(l.getLedger().getId()))
            .filter(l -> l.getJournalEntry() != null)
            .sorted(Comparator.comparing(l -> l.getJournalEntry().getEntryDate()))
            .toList();

        BigDecimal openingDebit = BigDecimal.ZERO;
        BigDecimal openingCredit = BigDecimal.ZERO;
        List<StatementLine> periodLines = new ArrayList<>();

        for (JournalLine line : allLines) {
            LocalDate d = line.getJournalEntry().getEntryDate();
            BigDecimal dr = line.getDebit() != null ? line.getDebit() : BigDecimal.ZERO;
            BigDecimal cr = line.getCredit() != null ? line.getCredit() : BigDecimal.ZERO;

            if (d.isBefore(fromDate)) {
                openingDebit = openingDebit.add(dr);
                openingCredit = openingCredit.add(cr);
            } else if (!d.isAfter(toDate)) {
                periodLines.add(new StatementLine(
                    d,
                    line.getJournalEntry().getEntryNumber(),
                    line.getJournalEntry().getNarration(),
                    dr,
                    cr
                ));
            }
        }

        BigDecimal openingBalance = openingDebit.subtract(openingCredit);

        return new LedgerStatement(ledger, openingBalance, periodLines);
    }

    /**
     * Generates Trial Balance where Total Debits must equal Total Credits.
     */
    public TrialBalance generateTrialBalance(LocalDate asOfDate) {
        checkAdminAccess();
        List<Ledger> ledgers = ledgerRepository.findAll();
        List<TrialBalanceRow> rows = new ArrayList<>();

        BigDecimal grandTotalDebit = BigDecimal.ZERO;
        BigDecimal grandTotalCredit = BigDecimal.ZERO;

        for (Ledger ledger : ledgers) {
            List<JournalLine> lines = journalLineRepository.findAll().stream()
                .filter(l -> l.getLedger() != null && ledger.getId().equals(l.getLedger().getId()))
                .filter(l -> l.getJournalEntry() != null && !l.getJournalEntry().getEntryDate().isAfter(asOfDate))
                .toList();

            BigDecimal totalDr = lines.stream()
                .map(l -> l.getDebit() != null ? l.getDebit() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal totalCr = lines.stream()
                .map(l -> l.getCredit() != null ? l.getCredit() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal net = totalDr.subtract(totalCr);
            BigDecimal rowDr = BigDecimal.ZERO;
            BigDecimal rowCr = BigDecimal.ZERO;

            if (net.compareTo(BigDecimal.ZERO) > 0) {
                rowDr = net;
                grandTotalDebit = grandTotalDebit.add(rowDr);
            } else if (net.compareTo(BigDecimal.ZERO) < 0) {
                rowCr = net.abs();
                grandTotalCredit = grandTotalCredit.add(rowCr);
            }

            if (rowDr.compareTo(BigDecimal.ZERO) != 0 || rowCr.compareTo(BigDecimal.ZERO) != 0) {
                rows.add(new TrialBalanceRow(ledger.getCode(), ledger.getName(),
                    ledger.getAccountGroup() != null ? ledger.getAccountGroup().getName() : "General",
                    rowDr, rowCr));
            }
        }

        boolean isBalanced = grandTotalDebit.compareTo(grandTotalCredit) == 0;
        return new TrialBalance(rows, grandTotalDebit, grandTotalCredit, isBalanced);
    }

    /**
     * Profit & Loss Statement (Income Statement)
     */
    public ProfitAndLossStatement generateProfitAndLossStatement(LocalDate fromDate, LocalDate toDate) {
        checkAdminAccess();
        BigDecimal grossSales = BigDecimal.ZERO;
        BigDecimal salesReturns = BigDecimal.ZERO;
        BigDecimal inwardPurchases = BigDecimal.ZERO;
        BigDecimal directExpenses = BigDecimal.ZERO;
        List<ExpenseItem> operatingExpenses = new ArrayList<>();
        BigDecimal totalOperatingExpenses = BigDecimal.ZERO;

        List<Ledger> ledgers = ledgerRepository.findAll();
        for (Ledger ledger : ledgers) {
            List<JournalLine> lines = journalLineRepository.findAll().stream()
                .filter(l -> l.getLedger() != null && ledger.getId().equals(l.getLedger().getId()))
                .filter(l -> l.getJournalEntry() != null)
                .filter(l -> {
                    LocalDate d = l.getJournalEntry().getEntryDate();
                    return d != null && !d.isBefore(fromDate) && !d.isAfter(toDate);
                })
                .toList();

            BigDecimal totalDr = lines.stream()
                .map(l -> l.getDebit() != null ? l.getDebit() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal totalCr = lines.stream()
                .map(l -> l.getCredit() != null ? l.getCredit() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

            String name = ledger.getName() != null ? ledger.getName() : "";
            String groupName = ledger.getAccountGroup() != null ? ledger.getAccountGroup().getName() : "";

            if (name.contains("Sales Return")) {
                salesReturns = salesReturns.add(totalDr.subtract(totalCr).max(BigDecimal.ZERO));
            } else if (name.contains("Sales") || groupName.contains("Incomes") || groupName.contains("Direct Incomes")) {
                grossSales = grossSales.add(totalCr.subtract(totalDr).max(BigDecimal.ZERO));
            } else if (name.contains("Purchase") || groupName.contains("Purchase Accounts")) {
                inwardPurchases = inwardPurchases.add(totalDr.subtract(totalCr).max(BigDecimal.ZERO));
            } else if (groupName.contains("Direct Expenses")) {
                directExpenses = directExpenses.add(totalDr.subtract(totalCr).max(BigDecimal.ZERO));
            } else if (groupName.contains("Expenses") || groupName.contains("Indirect Expenses")) {
                BigDecimal expAmt = totalDr.subtract(totalCr).max(BigDecimal.ZERO);
                if (expAmt.compareTo(BigDecimal.ZERO) > 0) {
                    operatingExpenses.add(new ExpenseItem(ledger.getName(), groupName, expAmt));
                    totalOperatingExpenses = totalOperatingExpenses.add(expAmt);
                }
            }
        }

        BigDecimal netSalesRevenue = grossSales.subtract(salesReturns).max(BigDecimal.ZERO);

        // Calculate Closing Stock
        BigDecimal closingStock = BigDecimal.ZERO;
        if (batchRepository != null) {
            closingStock = batchRepository.findAll().stream()
                .filter(b -> b.getCurrentStock() > 0)
                .map(b -> (b.getPurchasePrice() != null ? b.getPurchasePrice() : BigDecimal.ZERO).multiply(BigDecimal.valueOf(b.getCurrentStock())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal openingStock = BigDecimal.ZERO; // For period beginning
        BigDecimal cogs = openingStock.add(inwardPurchases).add(directExpenses).subtract(closingStock).max(BigDecimal.ZERO);
        BigDecimal grossProfit = netSalesRevenue.subtract(cogs);

        BigDecimal grossProfitMargin = netSalesRevenue.compareTo(BigDecimal.ZERO) > 0
            ? grossProfit.divide(netSalesRevenue, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;

        BigDecimal netProfit = grossProfit.subtract(totalOperatingExpenses);
        BigDecimal netProfitMargin = netSalesRevenue.compareTo(BigDecimal.ZERO) > 0
            ? netProfit.divide(netSalesRevenue, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;

        return new ProfitAndLossStatement(
            fromDate, toDate,
            grossSales, salesReturns, netSalesRevenue,
            openingStock, inwardPurchases, directExpenses, closingStock, cogs,
            grossProfit, grossProfitMargin,
            operatingExpenses, totalOperatingExpenses,
            netProfit, netProfitMargin,
            netProfit.compareTo(BigDecimal.ZERO) >= 0
        );
    }

    /**
     * Balance Sheet as of Date
     */
    public BalanceSheet generateBalanceSheet(LocalDate asOfDate) {
        checkAdminAccess();
        BigDecimal cashInHand = BigDecimal.ZERO;
        BigDecimal bankBalances = BigDecimal.ZERO;
        BigDecimal sundryDebtors = BigDecimal.ZERO;
        BigDecimal inputGstCredit = BigDecimal.ZERO;
        BigDecimal sundryCreditors = BigDecimal.ZERO;
        BigDecimal outputGstLiability = BigDecimal.ZERO;
        BigDecimal capitalAccount = BigDecimal.ZERO;

        List<BalanceSheetItem> otherCurrentAssets = new ArrayList<>();
        List<BalanceSheetItem> fixedAssets = new ArrayList<>();
        List<BalanceSheetItem> otherCurrentLiabilities = new ArrayList<>();

        List<Ledger> ledgers = ledgerRepository.findAll();
        for (Ledger ledger : ledgers) {
            List<JournalLine> lines = journalLineRepository.findAll().stream()
                .filter(l -> l.getLedger() != null && ledger.getId().equals(l.getLedger().getId()))
                .filter(l -> l.getJournalEntry() != null && !l.getJournalEntry().getEntryDate().isAfter(asOfDate))
                .toList();

            BigDecimal dr = lines.stream().map(l -> l.getDebit() != null ? l.getDebit() : BigDecimal.ZERO).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal cr = lines.stream().map(l -> l.getCredit() != null ? l.getCredit() : BigDecimal.ZERO).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal net = dr.subtract(cr);

            String name = ledger.getName() != null ? ledger.getName() : "";
            String group = ledger.getAccountGroup() != null ? ledger.getAccountGroup().getName() : "";

            if (name.contains("Cash in Hand") || name.equalsIgnoreCase("Cash")) {
                cashInHand = cashInHand.add(net.max(BigDecimal.ZERO));
            } else if (name.contains("Bank") || name.contains("UPI") || name.contains("Card")) {
                bankBalances = bankBalances.add(net.max(BigDecimal.ZERO));
            } else if (group.contains("Sundry Debtors") || name.contains("Debtors")) {
                sundryDebtors = sundryDebtors.add(net.max(BigDecimal.ZERO));
            } else if (name.contains("Input CGST") || name.contains("Input SGST") || name.contains("Input IGST") || name.contains("Input GST")) {
                inputGstCredit = inputGstCredit.add(net.max(BigDecimal.ZERO));
            } else if (group.contains("Sundry Creditors") || name.contains("Creditors") || group.contains("Payables")) {
                sundryCreditors = sundryCreditors.add(net.negate().max(BigDecimal.ZERO));
            } else if (name.contains("Output CGST") || name.contains("Output SGST") || name.contains("Output IGST") || name.contains("Output GST")) {
                outputGstLiability = outputGstLiability.add(net.negate().max(BigDecimal.ZERO));
            } else if (group.contains("Capital Account") || name.contains("Capital")) {
                capitalAccount = capitalAccount.add(net.negate().max(BigDecimal.ZERO));
            } else if (group.contains("Fixed Assets")) {
                if (net.compareTo(BigDecimal.ZERO) > 0) {
                    fixedAssets.add(new BalanceSheetItem(name, group, net));
                }
            } else if (group.contains("Current Assets") && net.compareTo(BigDecimal.ZERO) > 0) {
                otherCurrentAssets.add(new BalanceSheetItem(name, group, net));
            } else if (group.contains("Current Liabilities") && net.compareTo(BigDecimal.ZERO) < 0) {
                otherCurrentLiabilities.add(new BalanceSheetItem(name, group, net.abs()));
            }
        }

        BigDecimal closingStock = BigDecimal.ZERO;
        if (batchRepository != null) {
            closingStock = batchRepository.findAll().stream()
                .filter(b -> b.getCurrentStock() > 0)
                .map(b -> (b.getPurchasePrice() != null ? b.getPurchasePrice() : BigDecimal.ZERO).multiply(BigDecimal.valueOf(b.getCurrentStock())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal totalCurrentAssets = cashInHand.add(bankBalances).add(sundryDebtors).add(closingStock).add(inputGstCredit)
            .add(otherCurrentAssets.stream().map(i -> i.amount).reduce(BigDecimal.ZERO, BigDecimal::add));

        BigDecimal totalFixedAssets = fixedAssets.stream().map(i -> i.amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalAssets = totalCurrentAssets.add(totalFixedAssets);

        BigDecimal totalCurrentLiabilities = sundryCreditors.add(outputGstLiability)
            .add(otherCurrentLiabilities.stream().map(i -> i.amount).reduce(BigDecimal.ZERO, BigDecimal::add));

        // Retained Earnings (Profit from Operations up to asOfDate)
        ProfitAndLossStatement pnl = generateProfitAndLossStatement(LocalDate.of(asOfDate.getYear(), 1, 1), asOfDate);
        BigDecimal retainedEarnings = pnl.netProfit;

        BigDecimal totalEquity = capitalAccount.add(retainedEarnings);
        BigDecimal totalLiabilitiesAndEquity = totalCurrentLiabilities.add(totalEquity);

        boolean isBalanced = totalAssets.compareTo(totalLiabilitiesAndEquity) == 0;
        BigDecimal difference = totalAssets.subtract(totalLiabilitiesAndEquity).abs();

        return new BalanceSheet(
            asOfDate,
            cashInHand, bankBalances, sundryDebtors, closingStock, inputGstCredit,
            otherCurrentAssets, totalCurrentAssets,
            fixedAssets, totalFixedAssets, totalAssets,
            sundryCreditors, outputGstLiability, otherCurrentLiabilities, totalCurrentLiabilities,
            capitalAccount, retainedEarnings, totalEquity,
            totalLiabilitiesAndEquity, isBalanced, difference
        );
    }

    /**
     * Cash and Bank Account running statement
     */
    public CashAndBankSummary getCashAndBankSummary(LocalDate fromDate, LocalDate toDate) {
        List<Ledger> ledgers = ledgerRepository.findAll().stream()
            .filter(l -> {
                String n = l.getName() != null ? l.getName().toLowerCase() : "";
                String g = l.getAccountGroup() != null ? l.getAccountGroup().getName().toLowerCase() : "";
                return n.contains("cash") || n.contains("bank") || n.contains("upi") || n.contains("card") || g.contains("bank");
            })
            .toList();

        List<CashAccountRow> rows = new ArrayList<>();
        BigDecimal totalOpening = BigDecimal.ZERO;
        BigDecimal totalReceipts = BigDecimal.ZERO;
        BigDecimal totalPayments = BigDecimal.ZERO;
        BigDecimal totalClosing = BigDecimal.ZERO;

        for (Ledger ledger : ledgers) {
            List<JournalLine> allLines = journalLineRepository.findAll().stream()
                .filter(l -> l.getLedger() != null && ledger.getId().equals(l.getLedger().getId()))
                .filter(l -> l.getJournalEntry() != null)
                .toList();

            BigDecimal openingDr = BigDecimal.ZERO;
            BigDecimal openingCr = BigDecimal.ZERO;
            BigDecimal periodDr = BigDecimal.ZERO;
            BigDecimal periodCr = BigDecimal.ZERO;

            for (JournalLine line : allLines) {
                LocalDate d = line.getJournalEntry().getEntryDate();
                BigDecimal dr = line.getDebit() != null ? line.getDebit() : BigDecimal.ZERO;
                BigDecimal cr = line.getCredit() != null ? line.getCredit() : BigDecimal.ZERO;

                if (d.isBefore(fromDate)) {
                    openingDr = openingDr.add(dr);
                    openingCr = openingCr.add(cr);
                } else if (!d.isAfter(toDate)) {
                    periodDr = periodDr.add(dr);
                    periodCr = periodCr.add(cr);
                }
            }

            BigDecimal openingBalance = openingDr.subtract(openingCr);
            BigDecimal closingBalance = openingBalance.add(periodDr).subtract(periodCr);

            rows.add(new CashAccountRow(ledger.getName(), openingBalance, periodDr, periodCr, closingBalance));
            totalOpening = totalOpening.add(openingBalance);
            totalReceipts = totalReceipts.add(periodDr);
            totalPayments = totalPayments.add(periodCr);
            totalClosing = totalClosing.add(closingBalance);
        }

        return new CashAndBankSummary(fromDate, toDate, rows, totalOpening, totalReceipts, totalPayments, totalClosing);
    }

    /**
     * Manual Balanced Journal Voucher Entry
     */
    @Transactional
    public JournalEntry createManualJournalVoucher(String voucherType, String narration, LocalDate date,
                                                  String financialYearId, List<JournalLineRequest> lines,
                                                  String actorId, String actorName, String actorRole) {
        if (lines == null || lines.size() < 2) {
            throw new IllegalArgumentException("Journal voucher must contain at least 2 entries (one Debit and one Credit).");
        }

        FinancialYear fy = financialYearRepository.findById(financialYearId)
            .orElseThrow(() -> new IllegalArgumentException("Financial Year not found: " + financialYearId));

        if (fy.isClosed()) {
            throw new IllegalStateException("Cannot post journal voucher in closed Financial Year: " + fy.getName());
        }

        BigDecimal totalDr = BigDecimal.ZERO;
        BigDecimal totalCr = BigDecimal.ZERO;

        for (JournalLineRequest req : lines) {
            totalDr = totalDr.add(req.debit != null ? req.debit : BigDecimal.ZERO);
            totalCr = totalCr.add(req.credit != null ? req.credit : BigDecimal.ZERO);
        }

        if (totalDr.compareTo(totalCr) != 0 || totalDr.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(String.format("Unbalanced Journal Voucher! Total Debits (₹%s) must equal Total Credits (₹%s) and be > 0.",
                totalDr, totalCr));
        }

        JournalEntry voucher = new JournalEntry();
        voucher.setId(UUID.randomUUID().toString());
        voucher.setVoucherNumber("VOC/MAN/" + System.currentTimeMillis());
        voucher.setVoucherType(voucherType != null ? voucherType : "Journal");
        voucher.setFinancialYear(fy);
        voucher.setNarration(narration);
        voucher.setDate(date != null ? date.atStartOfDay() : LocalDateTime.now());
        voucher = journalEntryRepository.save(voucher);

        for (JournalLineRequest req : lines) {
            Ledger ledger = ledgerRepository.findById(req.ledgerId)
                .orElseThrow(() -> new IllegalArgumentException("Ledger not found: " + req.ledgerId));

            JournalLine line = new JournalLine();
            line.setId(UUID.randomUUID().toString());
            line.setJournalEntry(voucher);
            line.setLedger(ledger);
            line.setDebit(req.debit != null ? req.debit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
            line.setCredit(req.credit != null ? req.credit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
            journalLineRepository.save(line);

            // Update ledger balance
            BigDecimal netDelta = (req.debit != null ? req.debit : BigDecimal.ZERO)
                .subtract(req.credit != null ? req.credit : BigDecimal.ZERO);
            ledger.setCurrentBalance(ledger.getCurrentBalance().add(netDelta));
            ledgerRepository.save(ledger);
        }

        if (auditLogRepository != null) {
            AuditLog audit = new AuditLog();
            audit.setId("aud_" + System.currentTimeMillis());
            audit.setAction("CREATE_MANUAL_JOURNAL");
            audit.setEntityType("JournalEntry");
            audit.setEntityId(voucher.getId());
            audit.setActorId(actorId);
            audit.setActorName(actorName);
            audit.setActorRole(actorRole);
            audit.setReason(narration);
            audit.setDetails(String.format("Manual voucher %s posted with total ₹%s", voucher.getVoucherNumber(), totalDr));
            audit.setTimestamp(LocalDateTime.now());
            auditLogRepository.save(audit);
        }

        return voucher;
    }

    /**
     * Financial Year Closing Workflow
     */
    @Transactional
    public boolean closeFinancialYear(String fyId, String userId) {
        FinancialYear fy = financialYearRepository.findById(fyId)
            .orElseThrow(() -> new IllegalArgumentException("Financial Year not found: " + fyId));

        if (fy.isClosed()) {
            throw new IllegalStateException("Financial year is already closed: " + fy.getName());
        }

        TrialBalance tb = generateTrialBalance(fy.getEndDateAsLocalDate());
        if (!tb.isBalanced) {
            throw new IllegalStateException("Cannot close financial year! Trial balance is out of balance by ₹" +
                tb.totalDebit.subtract(tb.totalCredit).abs());
        }

        fy.setActive(false);
        fy.setClosed(true);
        financialYearRepository.save(fy);

        // Create audit entry
        if (auditLogRepository != null) {
            AuditLog audit = new AuditLog();
            audit.setId("aud_" + System.currentTimeMillis());
            audit.setAction("CLOSE_FINANCIAL_YEAR");
            audit.setEntityType("FinancialYear");
            audit.setEntityId(fy.getId());
            audit.setActorId(userId);
            audit.setDetails("Financial Year " + fy.getName() + " closed successfully with balanced accounts.");
            audit.setTimestamp(LocalDateTime.now());
            auditLogRepository.save(audit);
        }

        return true;
    }

    // --- DTO Classes ---

    public static class JournalLineRequest {
        public String ledgerId;
        public BigDecimal debit = BigDecimal.ZERO;
        public BigDecimal credit = BigDecimal.ZERO;

        public JournalLineRequest() {}
        public JournalLineRequest(String ledgerId, BigDecimal debit, BigDecimal credit) {
            this.ledgerId = ledgerId;
            this.debit = debit;
            this.credit = credit;
        }
    }

    public static class ExpenseItem {
        public final String accountName;
        public final String groupName;
        public final BigDecimal amount;

        public ExpenseItem(String accountName, String groupName, BigDecimal amount) {
            this.accountName = accountName;
            this.groupName = groupName;
            this.amount = amount;
        }

        public String getAccountName() { return accountName; }
        public String getGroupName() { return groupName; }
        public BigDecimal getAmount() { return amount; }
    }

    public static class ProfitAndLossStatement {
        public final LocalDate fromDate;
        public final LocalDate toDate;
        public final BigDecimal grossSales;
        public final BigDecimal salesReturns;
        public final BigDecimal netSalesRevenue;
        public final BigDecimal openingStock;
        public final BigDecimal inwardPurchases;
        public final BigDecimal directExpenses;
        public final BigDecimal closingStock;
        public final BigDecimal cogs;
        public final BigDecimal grossProfit;
        public final BigDecimal grossProfitMarginPercent;
        public final List<ExpenseItem> operatingExpenses;
        public final BigDecimal totalOperatingExpenses;
        public final BigDecimal netProfit;
        public final BigDecimal netProfitMarginPercent;
        public final boolean isNetProfit;

        public ProfitAndLossStatement(LocalDate fromDate, LocalDate toDate,
                                      BigDecimal grossSales, BigDecimal salesReturns, BigDecimal netSalesRevenue,
                                      BigDecimal openingStock, BigDecimal inwardPurchases, BigDecimal directExpenses,
                                      BigDecimal closingStock, BigDecimal cogs, BigDecimal grossProfit,
                                      BigDecimal grossProfitMarginPercent, List<ExpenseItem> operatingExpenses,
                                      BigDecimal totalOperatingExpenses, BigDecimal netProfit,
                                      BigDecimal netProfitMarginPercent, boolean isNetProfit) {
            this.fromDate = fromDate;
            this.toDate = toDate;
            this.grossSales = grossSales;
            this.salesReturns = salesReturns;
            this.netSalesRevenue = netSalesRevenue;
            this.openingStock = openingStock;
            this.inwardPurchases = inwardPurchases;
            this.directExpenses = directExpenses;
            this.closingStock = closingStock;
            this.cogs = cogs;
            this.grossProfit = grossProfit;
            this.grossProfitMarginPercent = grossProfitMarginPercent;
            this.operatingExpenses = operatingExpenses;
            this.totalOperatingExpenses = totalOperatingExpenses;
            this.netProfit = netProfit;
            this.netProfitMarginPercent = netProfitMarginPercent;
            this.isNetProfit = isNetProfit;
        }
    }

    public static class BalanceSheetItem {
        public final String name;
        public final String category;
        public final BigDecimal amount;

        public BalanceSheetItem(String name, String category, BigDecimal amount) {
            this.name = name;
            this.category = category;
            this.amount = amount;
        }
    }

    public static class BalanceSheet {
        public final LocalDate asOfDate;
        public final BigDecimal cashInHand;
        public final BigDecimal bankBalances;
        public final BigDecimal sundryDebtors;
        public final BigDecimal closingStockValuation;
        public final BigDecimal inputGstCredit;
        public final List<BalanceSheetItem> otherCurrentAssets;
        public final BigDecimal totalCurrentAssets;
        public final List<BalanceSheetItem> fixedAssets;
        public final BigDecimal totalFixedAssets;
        public final BigDecimal totalAssets;

        public final BigDecimal sundryCreditors;
        public final BigDecimal outputGstLiability;
        public final List<BalanceSheetItem> otherCurrentLiabilities;
        public final BigDecimal totalCurrentLiabilities;

        public final BigDecimal capitalAccount;
        public final BigDecimal retainedEarnings;
        public final BigDecimal totalEquity;
        public final BigDecimal totalLiabilitiesAndEquity;
        public final boolean isBalanced;
        public final BigDecimal difference;

        public BalanceSheet(LocalDate asOfDate,
                            BigDecimal cashInHand, BigDecimal bankBalances, BigDecimal sundryDebtors,
                            BigDecimal closingStockValuation, BigDecimal inputGstCredit,
                            List<BalanceSheetItem> otherCurrentAssets, BigDecimal totalCurrentAssets,
                            List<BalanceSheetItem> fixedAssets, BigDecimal totalFixedAssets, BigDecimal totalAssets,
                            BigDecimal sundryCreditors, BigDecimal outputGstLiability,
                            List<BalanceSheetItem> otherCurrentLiabilities, BigDecimal totalCurrentLiabilities,
                            BigDecimal capitalAccount, BigDecimal retainedEarnings, BigDecimal totalEquity,
                            BigDecimal totalLiabilitiesAndEquity, boolean isBalanced, BigDecimal difference) {
            this.asOfDate = asOfDate;
            this.cashInHand = cashInHand;
            this.bankBalances = bankBalances;
            this.sundryDebtors = sundryDebtors;
            this.closingStockValuation = closingStockValuation;
            this.inputGstCredit = inputGstCredit;
            this.otherCurrentAssets = otherCurrentAssets;
            this.totalCurrentAssets = totalCurrentAssets;
            this.fixedAssets = fixedAssets;
            this.totalFixedAssets = totalFixedAssets;
            this.totalAssets = totalAssets;
            this.sundryCreditors = sundryCreditors;
            this.outputGstLiability = outputGstLiability;
            this.otherCurrentLiabilities = otherCurrentLiabilities;
            this.totalCurrentLiabilities = totalCurrentLiabilities;
            this.capitalAccount = capitalAccount;
            this.retainedEarnings = retainedEarnings;
            this.totalEquity = totalEquity;
            this.totalLiabilitiesAndEquity = totalLiabilitiesAndEquity;
            this.isBalanced = isBalanced;
            this.difference = difference;
        }
    }

    public static class CashAccountRow {
        public final String accountName;
        public final BigDecimal openingBalance;
        public final BigDecimal receipts;
        public final BigDecimal payments;
        public final BigDecimal closingBalance;

        public CashAccountRow(String accountName, BigDecimal openingBalance, BigDecimal receipts, BigDecimal payments, BigDecimal closingBalance) {
            this.accountName = accountName;
            this.openingBalance = openingBalance;
            this.receipts = receipts;
            this.payments = payments;
            this.closingBalance = closingBalance;
        }

        public String getAccountName() { return accountName; }
        public BigDecimal getOpeningBalance() { return openingBalance; }
        public BigDecimal getReceipts() { return receipts; }
        public BigDecimal getPayments() { return payments; }
        public BigDecimal getClosingBalance() { return closingBalance; }
    }

    public static class CashAndBankSummary {
        public final LocalDate fromDate;
        public final LocalDate toDate;
        public final List<CashAccountRow> accounts;
        public final BigDecimal totalOpening;
        public final BigDecimal totalReceipts;
        public final BigDecimal totalPayments;
        public final BigDecimal totalClosing;

        public CashAndBankSummary(LocalDate fromDate, LocalDate toDate, List<CashAccountRow> accounts,
                                  BigDecimal totalOpening, BigDecimal totalReceipts, BigDecimal totalPayments, BigDecimal totalClosing) {
            this.fromDate = fromDate;
            this.toDate = toDate;
            this.accounts = accounts;
            this.totalOpening = totalOpening;
            this.totalReceipts = totalReceipts;
            this.totalPayments = totalPayments;
            this.totalClosing = totalClosing;
        }
    }

    public static class StatementLine {
        public final LocalDate date;
        public final String voucherNo;
        public final String narration;
        public final BigDecimal debit;
        public final BigDecimal credit;

        public StatementLine(LocalDate date, String voucherNo, String narration, BigDecimal debit, BigDecimal credit) {
            this.date = date;
            this.voucherNo = voucherNo;
            this.narration = narration;
            this.debit = debit;
            this.credit = credit;
        }

        public LocalDate getDate() { return date; }
        public String getVoucherNo() { return voucherNo; }
        public String getNarration() { return narration; }
        public BigDecimal getDebit() { return debit; }
        public BigDecimal getCredit() { return credit; }
    }

    public static class LedgerStatement {
        public final Ledger ledger;
        public final BigDecimal openingBalance;
        public final List<StatementLine> lines;

        public LedgerStatement(Ledger ledger, BigDecimal openingBalance, List<StatementLine> lines) {
            this.ledger = ledger;
            this.openingBalance = openingBalance;
            this.lines = lines;
        }
    }

    public static class TrialBalanceRow {
        public final String code;
        public final String name;
        public final String group;
        public final BigDecimal debit;
        public final BigDecimal credit;

        public TrialBalanceRow(String code, String name, String group, BigDecimal debit, BigDecimal credit) {
            this.code = code;
            this.name = name;
            this.group = group;
            this.debit = debit;
            this.credit = credit;
        }

        public String getCode() { return code; }
        public String getName() { return name; }
        public String getGroup() { return group; }
        public BigDecimal getDebit() { return debit; }
        public BigDecimal getCredit() { return credit; }
    }

    public static class TrialBalance {
        public final List<TrialBalanceRow> rows;
        public final BigDecimal totalDebit;
        public final BigDecimal totalCredit;
        public final boolean isBalanced;

        public TrialBalance(List<TrialBalanceRow> rows, BigDecimal totalDebit, BigDecimal totalCredit, boolean isBalanced) {
            this.rows = rows;
            this.totalDebit = totalDebit;
            this.totalCredit = totalCredit;
            this.isBalanced = isBalanced;
        }
    }
}
