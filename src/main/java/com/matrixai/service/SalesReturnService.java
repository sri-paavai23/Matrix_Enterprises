package com.matrixai.service;

import com.matrixai.entity.*;
import com.matrixai.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class SalesReturnService {

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private SalesReturnRepository salesReturnRepository;

    @Autowired
    private BatchRepository batchRepository;

    @Autowired
    private StockAdjustmentRepository stockAdjustmentRepository;

    @Autowired
    private JournalEntryRepository journalEntryRepository;

    @Autowired
    private JournalLineRepository journalLineRepository;

    @Autowired
    private LedgerRepository ledgerRepository;

    @Autowired
    private AccountGroupRepository accountGroupRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private FinancialYearRepository financialYearRepository;

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public String processReturn(String saleId, double refundAmount, String reason, String actorId, String actorName, String actorRole) {
        return processReturn(saleId, BigDecimal.valueOf(refundAmount).setScale(2, RoundingMode.HALF_UP), reason, actorId, actorName, actorRole);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public String processReturn(String saleId, BigDecimal refundAmount, String reason, String actorId, String actorName, String actorRole) {
        if (refundAmount == null || refundAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Refund amount must be greater than zero.");
        }
        refundAmount = refundAmount.setScale(2, RoundingMode.HALF_UP);

        Sale sale = saleRepository.findById(saleId)
                .orElseThrow(() -> new IllegalArgumentException("Sale not found: " + saleId));

        if (sale.getFinancialYear().isClosed()) {
            throw new IllegalStateException(String.format("BACKDATED RETURN PROHIBITED: Original sale was recorded in closed Financial Year '%s'.",
                    sale.getFinancialYear().getName()));
        }

        List<SalesReturn> existingReturns = salesReturnRepository.findByOriginalSaleId(saleId);
        BigDecimal alreadyRefunded = existingReturns.stream()
                .map(SalesReturn::getRefundAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal remainingRefundable = sale.getTotalAmount().subtract(alreadyRefunded).setScale(2, RoundingMode.HALF_UP);

        if (refundAmount.compareTo(remainingRefundable) > 0) {
            throw new IllegalStateException(String.format("Refund ceiling exceeded. Max refundable balance is ₹%s. Requested: ₹%s",
                    remainingRefundable, refundAmount));
        }

        SalesReturn salesReturn = new SalesReturn();
        salesReturn.setId(UUID.randomUUID().toString());
        salesReturn.setOriginalSale(sale);
        salesReturn.setRefundAmount(refundAmount);
        salesReturn.setReason(reason);
        salesReturn.setDate(LocalDateTime.now());
        salesReturn = salesReturnRepository.save(salesReturn);

        // Proportional stock restoration
        BigDecimal totalAmt = sale.getTotalAmount();
        BigDecimal refundRatio = totalAmt.compareTo(BigDecimal.ZERO) > 0
                ? refundAmount.divide(totalAmt, 6, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        for (SaleItem item : sale.getItems()) {
            BigDecimal itemQty = BigDecimal.valueOf(item.getQuantity());
            int restoreQty = itemQty.multiply(refundRatio).setScale(0, RoundingMode.HALF_UP).intValue();
            if (restoreQty > 0) {
                batchRepository.atomicStockIncrement(item.getBatch().getId(), restoreQty);

                StockAdjustment adj = new StockAdjustment();
                adj.setId(UUID.randomUUID().toString());
                adj.setBatch(item.getBatch());
                adj.setType("Addition");
                adj.setReason(String.format("Sales Return (Inv: %s)", sale.getInvoiceNumber()));
                adj.setQuantity(restoreQty);
                adj.setCreatedAt(LocalDateTime.now());
                stockAdjustmentRepository.save(adj);
            }
        }

        // Double-Entry Accounting Reversal (Credit Note Voucher)
        FinancialYear activeFy = financialYearRepository.findByIsActiveTrue()
                .orElse(sale.getFinancialYear());

        Ledger returnLedger = getOrCreateLedger("Sales Return Account", "Direct Incomes", "Dr", activeFy);
        String paymentLedgerName = "Cash in Hand";
        if ("UPI".equalsIgnoreCase(sale.getPaymentMode())) paymentLedgerName = "Bank Current Account (UPI)";
        else if ("CARD".equalsIgnoreCase(sale.getPaymentMode())) paymentLedgerName = "Bank Current Account (Card)";

        Ledger paymentLedger = getOrCreateLedger(paymentLedgerName, "Current Assets", "Dr", activeFy);

        JournalEntry voucher = new JournalEntry();
        voucher.setId(UUID.randomUUID().toString());
        voucher.setVoucherNumber("VOC/RET/" + System.currentTimeMillis());
        voucher.setVoucherType("Sales Return");
        voucher.setFinancialYear(activeFy);
        voucher.setNarration(String.format("Return for Inv %s: %s", sale.getInvoiceNumber(), reason));
        voucher.setDate(LocalDateTime.now());
        voucher = journalEntryRepository.save(voucher);

        // Debit Sales Return (reducing revenue), Credit Payment (cash refunded)
        createJournalLine(voucher, returnLedger, refundAmount, BigDecimal.ZERO);
        createJournalLine(voucher, paymentLedger, BigDecimal.ZERO, refundAmount);

        returnLedger.setCurrentBalance(returnLedger.getCurrentBalance().add(refundAmount));
        paymentLedger.setCurrentBalance(paymentLedger.getCurrentBalance().subtract(refundAmount));
        ledgerRepository.save(returnLedger);
        ledgerRepository.save(paymentLedger);

        // Audit Log
        AuditLog audit = new AuditLog();
        audit.setId(UUID.randomUUID().toString());
        audit.setAction("SALE_RETURN");
        audit.setEntityType("SALE");
        audit.setEntityId(sale.getId());
        audit.setActorId(actorId);
        audit.setActorName(actorName);
        audit.setActorRole(actorRole);
        audit.setReason(reason);
        audit.setDetails(String.format("{\"invoice\":\"%s\",\"refund\":%s}", sale.getInvoiceNumber(), refundAmount));
        audit.setTimestamp(LocalDateTime.now());
        auditLogRepository.save(audit);

        return salesReturn.getId();
    }

    private void createJournalLine(JournalEntry voucher, Ledger ledger, BigDecimal debit, BigDecimal credit) {
        JournalLine line = new JournalLine();
        line.setId(UUID.randomUUID().toString());
        line.setJournalEntry(voucher);
        line.setLedger(ledger);
        line.setDebit(debit != null ? debit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
        line.setCredit(credit != null ? credit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
        journalLineRepository.save(line);
    }

    private Ledger getOrCreateLedger(String name, String groupName, String balanceType, FinancialYear fy) {
        return ledgerRepository.findByNameAndFinancialYearId(name, fy.getId())
                .orElseGet(() -> {
                    AccountGroup group = accountGroupRepository.findByName(groupName)
                            .orElseGet(() -> {
                                AccountGroup g = new AccountGroup();
                                g.setId(UUID.randomUUID().toString());
                                g.setName(groupName);
                                g.setNature("Dr".equalsIgnoreCase(balanceType) ? "Asset" : "Liability");
                                return accountGroupRepository.save(g);
                            });

                    Ledger l = new Ledger();
                    l.setId(UUID.randomUUID().toString());
                    l.setName(name);
                    l.setAccountGroup(group);
                    l.setFinancialYear(fy);
                    l.setOpeningBalance(BigDecimal.ZERO);
                    l.setBalanceType(balanceType);
                    l.setCurrentBalance(BigDecimal.ZERO);
                    return ledgerRepository.save(l);
                });
    }
}

