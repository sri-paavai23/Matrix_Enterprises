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
import java.util.*;

@Service
public class PurchaseInwardService {

    @Autowired
    private PurchaseRepository purchaseRepository;

    @Autowired
    private PurchaseItemRepository purchaseItemRepository;

    @Autowired
    private VendorRepository vendorRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private BatchRepository batchRepository;

    @Autowired
    private FinancialYearRepository financialYearRepository;

    @Autowired
    private JournalEntryRepository journalEntryRepository;

    @Autowired
    private JournalLineRepository journalLineRepository;

    @Autowired
    private LedgerRepository ledgerRepository;

    @Autowired
    private AccountGroupRepository accountGroupRepository;

    @Autowired
    private StockAdjustmentRepository stockAdjustmentRepository;

    @Autowired(required = false)
    private com.matrixai.security.UserSession userSession;

    @Autowired
    private AuditLogRepository auditLogRepository;

    public static class InwardItemDto {
        public String productId;
        public String name;
        public String manufacturer;
        public String category;
        public String form = "TABLET";
        public String hsnCode = "30049099";
        public BigDecimal taxRate = BigDecimal.valueOf(12.0);
        public boolean isPrescriptionRequired;
        public boolean scheduleH1;
        public int packSize = 1;
        public String batchNumber;
        public LocalDateTime expiryDate;
        public BigDecimal mrp = BigDecimal.ZERO;
        public BigDecimal purchasePrice = BigDecimal.ZERO;
        public int currentStock;
        public String locationRack;

        public void setTaxRate(double r) { this.taxRate = BigDecimal.valueOf(r).setScale(2, RoundingMode.HALF_UP); }
        public void setMrp(double m) { this.mrp = BigDecimal.valueOf(m).setScale(2, RoundingMode.HALF_UP); }
        public void setPurchasePrice(double p) { this.purchasePrice = BigDecimal.valueOf(p).setScale(2, RoundingMode.HALF_UP); }
    }

    public static class InwardInvoiceRequest {
        public String vendorId;
        public String financialYearId;
        public String invoiceNumber;
        public BigDecimal totalAmount = BigDecimal.ZERO;
        public BigDecimal roundOff = BigDecimal.ZERO;
        public LocalDateTime invoiceDate;
        public List<InwardItemDto> items = new ArrayList<>();

        public void setTotalAmount(double a) { this.totalAmount = BigDecimal.valueOf(a).setScale(2, RoundingMode.HALF_UP); }
        public void setRoundOff(double r) { this.roundOff = BigDecimal.valueOf(r).setScale(2, RoundingMode.HALF_UP); }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public String processPurchaseInvoice(InwardInvoiceRequest request, String actorId, String actorName, String actorRole) {
        if (userSession != null && userSession.isStaff()) {
            throw new SecurityException("ACCESS DENIED: Staff role is not authorized to create or modify purchase invoices.");
        }
        if (request.items == null || request.items.isEmpty()) {
            throw new IllegalArgumentException("Purchase invoice contains no items.");
        }

        Vendor vendor = vendorRepository.findById(request.vendorId)
                .orElseThrow(() -> new IllegalArgumentException("Vendor not found: " + request.vendorId));

        FinancialYear fy = financialYearRepository.findById(request.financialYearId)
                .orElseThrow(() -> new IllegalArgumentException("Financial Year not found: " + request.financialYearId));

        if (fy.isClosed()) {
            throw new IllegalStateException("Cannot record inward purchase in a closed Financial Year.");
        }

        // Deduplication check
        if (purchaseRepository.existsByVendorIdAndInvoiceNumberAndFinancialYearId(request.vendorId, request.invoiceNumber, request.financialYearId)) {
            throw new IllegalStateException(String.format("Duplicate Invoice: Invoice #%s from vendor '%s' already recorded in this Financial Year.",
                    request.invoiceNumber, vendor.getCompanyName()));
        }

        LocalDateTime invDate = request.invoiceDate != null ? request.invoiceDate : LocalDateTime.now();

        Purchase purchase = new Purchase();
        purchase.setId(UUID.randomUUID().toString());
        purchase.setVendor(vendor);
        purchase.setInvoiceNumber(request.invoiceNumber);
        purchase.setTotalAmount(request.totalAmount);
        purchase.setStatus("Received");
        purchase.setFinancialYear(fy);
        purchase.setDate(invDate);
        purchase = purchaseRepository.save(purchase);

        // Core Accounting Masters
        Ledger purchaseLedger = getOrCreateLedger("Purchase Account", "Purchase Accounts", "Dr", fy);
        Ledger vendorLedger = getOrCreateLedger(vendor.getCompanyName(), "Sundry Creditors", "Cr", fy);
        Ledger roundOffLedger = getOrCreateLedger("Round Off Account", "Indirect Expenses", "Dr", fy);

        BigDecimal subtotalWithoutRound = request.totalAmount.subtract(request.roundOff).setScale(2, RoundingMode.HALF_UP);
        BigDecimal baseValue = subtotalWithoutRound.divide(new BigDecimal("1.12"), 2, RoundingMode.HALF_UP);
        BigDecimal taxValue = subtotalWithoutRound.subtract(baseValue).setScale(2, RoundingMode.HALF_UP);

        JournalEntry voucher = new JournalEntry();
        voucher.setId(UUID.randomUUID().toString());
        voucher.setVoucherNumber("PUR/" + vendor.getCompanyName().substring(0, Math.min(3, vendor.getCompanyName().length())).toUpperCase() + "/" + System.currentTimeMillis());
        voucher.setVoucherType("Purchase");
        voucher.setFinancialYear(fy);
        voucher.setPurchaseId(purchase.getId());
        voucher.setNarration(String.format("Purchase from %s Inv #%s", vendor.getCompanyName(), request.invoiceNumber));
        voucher.setDate(invDate);
        voucher = journalEntryRepository.save(voucher);

        BigDecimal totalDr = BigDecimal.ZERO;
        BigDecimal totalCr = BigDecimal.ZERO;

        // Debit: Purchase Account
        createJournalLine(voucher, purchaseLedger, baseValue, BigDecimal.ZERO);
        purchaseLedger.setCurrentBalance(purchaseLedger.getCurrentBalance().add(baseValue));
        ledgerRepository.save(purchaseLedger);
        totalDr = totalDr.add(baseValue);

        // Determine if vendor is intra-state (TN / 33) or inter-state
        String vendorGstin = vendor.getGstin() != null ? vendor.getGstin().trim().toUpperCase() : "";
        boolean isIntraState = vendorGstin.isEmpty() || vendorGstin.startsWith("33");

        if (taxValue.compareTo(BigDecimal.ZERO) > 0) {
            if (isIntraState) {
                BigDecimal halfTax = taxValue.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
                BigDecimal otherHalfTax = taxValue.subtract(halfTax);

                Ledger cgstLedger = getOrCreateLedger("Input CGST Account", "Duties & Taxes", "Dr", fy);
                createJournalLine(voucher, cgstLedger, halfTax, BigDecimal.ZERO);
                cgstLedger.setCurrentBalance(cgstLedger.getCurrentBalance().add(halfTax));
                ledgerRepository.save(cgstLedger);
                totalDr = totalDr.add(halfTax);

                Ledger sgstLedger = getOrCreateLedger("Input SGST Account", "Duties & Taxes", "Dr", fy);
                createJournalLine(voucher, sgstLedger, otherHalfTax, BigDecimal.ZERO);
                sgstLedger.setCurrentBalance(sgstLedger.getCurrentBalance().add(otherHalfTax));
                ledgerRepository.save(sgstLedger);
                totalDr = totalDr.add(otherHalfTax);
            } else {
                Ledger igstLedger = getOrCreateLedger("Input IGST Account", "Duties & Taxes", "Dr", fy);
                createJournalLine(voucher, igstLedger, taxValue, BigDecimal.ZERO);
                igstLedger.setCurrentBalance(igstLedger.getCurrentBalance().add(taxValue));
                ledgerRepository.save(igstLedger);
                totalDr = totalDr.add(taxValue);
            }
        }

        // Round Off adjustment line
        if (request.roundOff.compareTo(BigDecimal.ZERO) != 0) {
            boolean isDebit = request.roundOff.compareTo(BigDecimal.ZERO) > 0;
            BigDecimal absRound = request.roundOff.abs();
            createJournalLine(voucher, roundOffLedger, isDebit ? absRound : BigDecimal.ZERO, isDebit ? BigDecimal.ZERO : absRound);
            roundOffLedger.setCurrentBalance(roundOffLedger.getCurrentBalance().add(absRound));
            ledgerRepository.save(roundOffLedger);
            if (isDebit) {
                totalDr = totalDr.add(absRound);
            } else {
                totalCr = totalCr.add(absRound);
            }
        }

        // Credit: Vendor Payable Account
        createJournalLine(voucher, vendorLedger, BigDecimal.ZERO, request.totalAmount);
        vendorLedger.setCurrentBalance(vendorLedger.getCurrentBalance().add(request.totalAmount));
        ledgerRepository.save(vendorLedger);
        totalCr = totalCr.add(request.totalAmount);

        // Strict Invariant Check
        if (totalDr.compareTo(totalCr) != 0) {
            throw new IllegalStateException(String.format("INVARIANT VIOLATION: Double-entry purchase voucher out of balance! Dr: %s, Cr: %s",
                    totalDr, totalCr));
        }

        // Process Items & Create Batches
        for (InwardItemDto item : request.items) {
            Product product;
            if (item.productId != null && !item.productId.trim().isEmpty()) {
                product = productRepository.findById(item.productId).orElse(null);
            } else {
                product = null;
            }

            if (product == null) {
                product = new Product();
                product.setId(UUID.randomUUID().toString());
                product.setName(item.name.trim());
                product.setManufacturer(item.manufacturer != null ? item.manufacturer : "Standard Pharma");
                product.setCategory(item.category != null ? item.category : "General");
                product.setForm(item.form != null ? item.form : "TABLET");
                product.setHsnCode(item.hsnCode != null ? item.hsnCode : "30049099");
                product.setTaxRate(item.taxRate.doubleValue());
                product.setPrescriptionRequired(item.isPrescriptionRequired);
                product.setScheduleH1(item.scheduleH1);
                product.setPackSize(item.packSize > 0 ? item.packSize : 1);
                product = productRepository.save(product);
            }

            Batch batch = new Batch();
            batch.setId(UUID.randomUUID().toString());
            batch.setProduct(product);
            batch.setBatchNumber(item.batchNumber.trim());
            batch.setExpiryDate(item.expiryDate);
            batch.setMrp(item.mrp);
            batch.setPurchasePrice(item.purchasePrice);
            batch.setCurrentStock(item.currentStock);
            batch.setLocationRack(item.locationRack);
            batch.setCreatedAt(invDate);
            batch.setUpdatedAt(invDate);
            batch = batchRepository.save(batch);

            PurchaseItem purchaseItem = new PurchaseItem();
            purchaseItem.setId(UUID.randomUUID().toString());
            purchaseItem.setPurchase(purchase);
            purchaseItem.setBatch(batch);
            purchaseItem.setQuantity(item.currentStock);
            purchaseItem.setPurchasePrice(item.purchasePrice);
            purchaseItemRepository.save(purchaseItem);

            StockAdjustment stockAdj = new StockAdjustment();
            stockAdj.setId(UUID.randomUUID().toString());
            stockAdj.setBatch(batch);
            stockAdj.setType("Addition");
            stockAdj.setReason("Inward Purchase #" + request.invoiceNumber);
            stockAdj.setQuantity(item.currentStock);
            stockAdj.setCreatedAt(invDate);
            stockAdjustmentRepository.save(stockAdj);
        }

        AuditLog audit = new AuditLog();
        audit.setId(UUID.randomUUID().toString());
        audit.setAction("CREATE_PURCHASE");
        audit.setEntityType("PURCHASE");
        audit.setEntityId(purchase.getId());
        audit.setActorId(actorId);
        audit.setActorName(actorName);
        audit.setActorRole(actorRole);
        audit.setReason(String.format("Inward purchase %s recorded from %s", request.invoiceNumber, vendor.getCompanyName()));
        audit.setDetails(String.format("{\"invoice\":\"%s\",\"total\":%s,\"items\":%d}", request.invoiceNumber, request.totalAmount, request.items.size()));
        audit.setTimestamp(LocalDateTime.now());
        auditLogRepository.save(audit);

        return purchase.getId();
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

