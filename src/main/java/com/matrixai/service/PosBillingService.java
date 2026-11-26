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
public class PosBillingService {

    @Autowired
    private SaleRepository saleRepository;
    @Autowired
    private SaleItemRepository saleItemRepository;
    @Autowired
    private BatchRepository batchRepository;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private DoctorRepository doctorRepository;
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
    @Autowired
    private AuditLogRepository auditLogRepository;
    @Autowired
    private CounterSaleRepository counterSaleRepository;
    @Autowired
    private CounterSaleItemRepository counterSaleItemRepository;

    public static class CartItemDto {
        public String batchId;
        public int quantity;
        public BigDecimal unitPrice = BigDecimal.ZERO;
        public BigDecimal unitPurchasePrice = BigDecimal.ZERO;

        public CartItemDto() {
        }

        public CartItemDto(String batchId, int quantity, BigDecimal unitPrice, BigDecimal unitPurchasePrice) {
            this.batchId = batchId;
            this.quantity = quantity;
            this.unitPrice = unitPrice != null ? unitPrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
            this.unitPurchasePrice = unitPurchasePrice != null ? unitPurchasePrice.setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
        }

        // Bridge constructor for double
        public CartItemDto(String batchId, int quantity, double unitPrice, double unitPurchasePrice) {
            this(batchId, quantity, BigDecimal.valueOf(unitPrice), BigDecimal.valueOf(unitPurchasePrice));
        }
    }

    public static class SaleRequestDto {
        public String financialYearId;
        public String customerId;
        public String doctorId;
        public String newCustomerName;
        public String newCustomerPhone;
        public String newDoctorName;
        public String newDoctorRegNo;
        public List<CartItemDto> items = new ArrayList<>();
        public BigDecimal totalAmount = BigDecimal.ZERO;
        public BigDecimal totalTax = BigDecimal.ZERO;
        public BigDecimal roundOff = BigDecimal.ZERO;
        public String paymentMode = "CASH"; // "CASH", "UPI", "CARD"
        public String source = "POS"; // "POS", "COUNTER"
    }

    public static class SaleResponseDto {
        public boolean success;
        public String invoiceNumber;
        public String saleId;
        public BigDecimal grandTotal;
        public String message;

        public SaleResponseDto(boolean success, String invoiceNumber, String saleId, BigDecimal grandTotal,
                String message) {
            this.success = success;
            this.invoiceNumber = invoiceNumber;
            this.saleId = saleId;
            this.grandTotal = grandTotal != null ? grandTotal.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
            this.message = message;
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public SaleResponseDto processSale(SaleRequestDto request, String actorId, String actorName, String actorRole) {
        if (request.items == null || request.items.isEmpty()) {
            throw new IllegalArgumentException("Cannot checkout: Cart contains no items.");
        }

        // 1. Validate Active & Open Financial Year
        FinancialYear fy;
        if (request.financialYearId != null && !request.financialYearId.isEmpty()) {
            fy = financialYearRepository.findById(request.financialYearId)
                    .orElseThrow(() -> new IllegalStateException("Selected Financial Year not found."));
        } else {
            fy = financialYearRepository.findByIsActiveTrue()
                    .orElseThrow(() -> new IllegalStateException("No active Financial Year configured."));
        }

        if (fy.isClosed()) {
            throw new IllegalStateException("Fiscal period is closed. Backdated sales prohibited.");
        }

        LocalDateTime now = LocalDateTime.now();
        if (fy.getStartDate() != null && fy.getEndDate() != null) {
            if (now.isBefore(fy.getStartDate()) || now.isAfter(fy.getEndDate())) {
                throw new IllegalStateException("Current date is outside the active Financial Year boundaries.");
            }
        }

        // 2. Validate Items, Stock Availability & Drugs Regulations
        boolean requiresDoctor = false;
        BigDecimal computedProfit = BigDecimal.ZERO;

        for (CartItemDto item : request.items) {
            if (item.quantity <= 0) {
                throw new IllegalArgumentException("Quantity must be greater than zero.");
            }

            Batch batch = batchRepository.findById(item.batchId)
                    .orElseThrow(() -> new IllegalArgumentException("Batch not found with ID: " + item.batchId));

            // Statutorily forbid expired medicine sale
            if (batch.getExpiryDate() != null && batch.getExpiryDate().isBefore(now)) {
                throw new IllegalStateException(String.format(
                        "STATUTORY COMPLIANCE VIOLATION: Batch %s of product '%s' EXPIRED on %s. Cannot dispense expired medicines.",
                        batch.getBatchNumber(), batch.getProduct().getName(), batch.getExpiryDate().toLocalDate()));
            }

            // Check stock available
            if (batch.getCurrentStock() < item.quantity) {
                throw new IllegalStateException(
                        String.format("INSUFFICIENT STOCK: Batch %s only has %d unit(s) available. Requested: %d.",
                                batch.getBatchNumber(), batch.getCurrentStock(), item.quantity));
            }

            Product prod = batch.getProduct();
            if (prod != null && prod.isScheduleH1()) {
                requiresDoctor = true;
            }

            BigDecimal qty = BigDecimal.valueOf(item.quantity);
            BigDecimal lineProfit = item.unitPrice.subtract(item.unitPurchasePrice).multiply(qty);
            computedProfit = computedProfit.add(lineProfit);
        }

        // 3. Strict Schedule H1 Doctor / Prescriber validation
        Doctor doctor = null;
        if (request.doctorId != null && !request.doctorId.isEmpty()) {
            doctor = doctorRepository.findById(request.doctorId).orElse(null);
        }

        if (requiresDoctor) {
            boolean hasDoctorDetails = (doctor != null) ||
                    (request.newDoctorName != null && !request.newDoctorName.trim().isEmpty() &&
                            request.newDoctorRegNo != null && !request.newDoctorRegNo.trim().isEmpty());

            if (!hasDoctorDetails) {
                throw new IllegalStateException(
                        "SCHEDULE H1 COMPLIANCE: Prescription Doctor Name and Medical Council Registration Number are legally MANDATORY for Schedule H1 medicines.");
            }

            if (doctor == null && request.newDoctorName != null && !request.newDoctorName.trim().isEmpty()) {
                doctor = new Doctor();
                doctor.setId(UUID.randomUUID().toString());
                doctor.setName(request.newDoctorName.trim());
                doctor.setRegistrationNumber(request.newDoctorRegNo.trim());
                doctor = doctorRepository.save(doctor);
            }
        }

        // 4. Resolve or create Customer
        Customer customer = null;
        if (request.customerId != null && !request.customerId.isEmpty()) {
            customer = customerRepository.findById(request.customerId).orElse(null);
        } else if (request.newCustomerPhone != null && !request.newCustomerPhone.trim().isEmpty()) {
            String phone = request.newCustomerPhone.trim();
            customer = customerRepository.findByPhone(phone).orElseGet(() -> {
                Customer c = new Customer();
                c.setId(UUID.randomUUID().toString());
                c.setName((request.newCustomerName != null && !request.newCustomerName.trim().isEmpty())
                        ? request.newCustomerName.trim()
                        : "Walk-in");
                c.setPhone(phone);
                return customerRepository.save(c);
            });
        }

        // 5. Generate Invoice Number
        String datePrefix = String.format("%04d%02d", now.getYear(), now.getMonthValue());
        long seq = saleRepository.count() + 1;
        String invoiceNumber = String.format("INV-%s-%04d", datePrefix, seq);

        BigDecimal grandTotal = request.totalAmount.add(request.roundOff).setScale(2, RoundingMode.HALF_UP);

        Sale sale = new Sale();
        sale.setId(UUID.randomUUID().toString());
        sale.setInvoiceNumber(invoiceNumber);
        sale.setCustomer(customer);
        sale.setDoctor(doctor);
        sale.setTotalAmount(grandTotal);
        sale.setTotalTax(request.totalTax);
        sale.setTotalProfit(computedProfit.add(request.roundOff));
        sale.setRoundOff(request.roundOff);
        sale.setPaymentMode(request.paymentMode.toUpperCase());
        sale.setSource(request.source != null ? request.source : "POS");
        sale.setFinancialYear(fy);
        sale.setCreatedAt(now);

        sale = saleRepository.save(sale);

        // 6. Deduct Stock Atomically with Concurrency Conflict Guard
        for (CartItemDto item : request.items) {
            int updatedRows = batchRepository.atomicStockDecrement(item.batchId, item.quantity);
            if (updatedRows == 0) {
                throw new IllegalStateException(
                        "CONCURRENCY CONFLICT: Batch stock changed or insufficient. Transaction rolled back.");
            }

            Batch batch = batchRepository.findById(item.batchId).get();

            SaleItem saleItem = new SaleItem();
            saleItem.setId(UUID.randomUUID().toString());
            saleItem.setSale(sale);
            saleItem.setBatch(batch);
            saleItem.setQuantity(item.quantity);
            saleItem.setUnitPrice(item.unitPrice);
            saleItem.setUnitPurchasePrice(item.unitPurchasePrice);
            saleItemRepository.save(saleItem);

            StockAdjustment adjustment = new StockAdjustment();
            adjustment.setId(UUID.randomUUID().toString());
            adjustment.setBatch(batch);
            adjustment.setType("Reduction");
            adjustment.setReason("Sale " + invoiceNumber);
            adjustment.setQuantity(item.quantity);
            adjustment.setCreatedAt(now);
            stockAdjustmentRepository.save(adjustment);
        }

        // 7. Double-Entry Accounting Ledger Posting (Guaranteed Dr = Cr)
        postSalesJournalVoucher(sale, request, fy);

        // 8. Immutable Audit Log
        AuditLog audit = new AuditLog();
        audit.setId(UUID.randomUUID().toString());
        audit.setAction("CREATE_SALE");
        audit.setEntityType("SALE");
        audit.setEntityId(sale.getId());
        audit.setActorId(actorId);
        audit.setActorName(actorName);
        audit.setActorRole(actorRole);
        audit.setReason(request.source + " Sale Generated");
        audit.setDetails(
                String.format("{\"invoiceNumber\":\"%s\",\"total\":%s,\"tax\":%s,\"items\":%d,\"mode\":\"%s\"}",
                        invoiceNumber, grandTotal, request.totalTax, request.items.size(), request.paymentMode));
        audit.setTimestamp(now);
        auditLogRepository.save(audit);

        return new SaleResponseDto(true, invoiceNumber, sale.getId(), grandTotal, "Invoice generated successfully");
    }

    /**
     * Dedicated Counter Sale processing.
     * CRITICAL: Counter sales are stored EXCLUSIVELY in counter_sales and counter_sale_items.
     * They are NEVER inserted into the regular sale or saleitem tables.
     * Stock is decremented immediately and atomically.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public SaleResponseDto processCounterSale(SaleRequestDto request, String actorId, String actorName, String actorRole) {
        if (request.items == null || request.items.isEmpty()) {
            throw new IllegalArgumentException("Cart cannot be empty for counter checkout.");
        }

        LocalDateTime now = LocalDateTime.now();

        // 1. Resolve Financial Year
        FinancialYear fy;
        if (request.financialYearId != null) {
            fy = financialYearRepository.findById(request.financialYearId)
                    .orElseThrow(() -> new IllegalArgumentException("Financial Year not found: " + request.financialYearId));
        } else {
            fy = financialYearRepository.findByIsActiveTrue()
                    .orElseThrow(() -> new IllegalStateException("No active Financial Year configured."));
        }

        if (fy.isClosed()) {
            throw new IllegalStateException(String.format("Financial Year '%s' is closed. Counter sales cannot be billed in a closed FY.",
                    fy.getName()));
        }

        // 2. Validate Stock and Pre-compute Profit
        BigDecimal computedProfit = BigDecimal.ZERO;
        for (CartItemDto item : request.items) {
            Batch batch = batchRepository.findById(item.batchId)
                    .orElseThrow(() -> new IllegalArgumentException("Batch not found: " + item.batchId));

            if (batch.getExpiryDate() != null && batch.getExpiryDate().isBefore(now)) {
                throw new IllegalStateException("CRITICAL: Attempted counter sale of EXPIRED medicine batch " + batch.getBatchNumber());
            }

            if (batch.getCurrentStock() < item.quantity) {
                throw new IllegalStateException(String.format("INSUFFICIENT STOCK: Batch %s has %d units, requested: %d",
                        batch.getBatchNumber(), batch.getCurrentStock(), item.quantity));
            }

            BigDecimal unitMargin = item.unitPrice.subtract(item.unitPurchasePrice);
            computedProfit = computedProfit.add(unitMargin.multiply(BigDecimal.valueOf(item.quantity)));
        }

        // 3. Generate Counter Sale Receipt Number (CS-YYYYMM-XXXX)
        String datePrefix = String.format("%04d%02d", now.getYear(), now.getMonthValue());
        long seq = counterSaleRepository.count() + 1;
        String receiptNumber = String.format("CS-%s-%04d", datePrefix, seq);

        BigDecimal grandTotal = request.totalAmount.add(request.roundOff).setScale(2, RoundingMode.HALF_UP);

        // 4. Save to dedicated counter_sales table (NEVER touches 'sale' table)
        CounterSale counterSale = new CounterSale();
        counterSale.setId(UUID.randomUUID().toString());
        counterSale.setReceiptNumber(receiptNumber);
        counterSale.setCustomerName((request.newCustomerName != null && !request.newCustomerName.trim().isEmpty())
                ? request.newCustomerName.trim() : "Walk-in Customer");
        counterSale.setCustomerPhone(request.newCustomerPhone);
        counterSale.setTotalAmount(grandTotal);
        counterSale.setTotalTax(request.totalTax);
        counterSale.setTotalProfit(computedProfit.add(request.roundOff));
        counterSale.setRoundOff(request.roundOff);
        counterSale.setPaymentMode(request.paymentMode != null ? request.paymentMode.toUpperCase() : "CASH");
        counterSale.setFinancialYear(fy);
        counterSale.setCreatedAt(now);

        counterSale = counterSaleRepository.save(counterSale);

        // 5. Deduct Stock Atomically and Record Stock Adjustment
        for (CartItemDto item : request.items) {
            int updatedRows = batchRepository.atomicStockDecrement(item.batchId, item.quantity);
            if (updatedRows == 0) {
                throw new IllegalStateException("CONCURRENCY CONFLICT: Batch stock changed or insufficient. Counter sale rolled back.");
            }

            Batch batch = batchRepository.findById(item.batchId).get();

            CounterSaleItem csItem = new CounterSaleItem();
            csItem.setId(UUID.randomUUID().toString());
            csItem.setCounterSale(counterSale);
            csItem.setBatch(batch);
            csItem.setQuantity(item.quantity);
            csItem.setUnitPrice(item.unitPrice);
            csItem.setUnitPurchasePrice(item.unitPurchasePrice);
            counterSaleItemRepository.save(csItem);

            StockAdjustment adjustment = new StockAdjustment();
            adjustment.setId(UUID.randomUUID().toString());
            adjustment.setBatch(batch);
            adjustment.setType("Reduction");
            adjustment.setReason("Counter Sale " + receiptNumber);
            adjustment.setQuantity(item.quantity);
            adjustment.setCreatedAt(now);
            stockAdjustmentRepository.save(adjustment);
        }

        // 6. Audit Trail
        AuditLog audit = new AuditLog();
        audit.setId(UUID.randomUUID().toString());
        audit.setAction("CREATE_COUNTER_SALE");
        audit.setEntityType("COUNTER_SALE");
        audit.setEntityId(counterSale.getId());
        audit.setActorId(actorId);
        audit.setActorName(actorName);
        audit.setActorRole(actorRole);
        audit.setReason("Counter Sale (OTC) Generated");
        audit.setDetails(String.format("{\"receiptNumber\":\"%s\",\"total\":%s,\"tax\":%s,\"items\":%d,\"mode\":\"%s\"}",
                receiptNumber, grandTotal, request.totalTax, request.items.size(), request.paymentMode));
        audit.setTimestamp(now);
        auditLogRepository.save(audit);

        return new SaleResponseDto(true, receiptNumber, counterSale.getId(), grandTotal, "Counter Sale receipt generated successfully");
    }

    private void postSalesJournalVoucher(Sale sale, SaleRequestDto request, FinancialYear fy) {
        String paymentLedgerName = "Cash in Hand";
        String groupName = "Current Assets";
        if ("UPI".equalsIgnoreCase(request.paymentMode)) {
            paymentLedgerName = "Bank Current Account (UPI)";
            groupName = "Current Assets";
        } else if ("CARD".equalsIgnoreCase(request.paymentMode)) {
            paymentLedgerName = "Bank Current Account (Card)";
            groupName = "Current Assets";
        }

        Ledger debitLedger = getOrCreateLedger(paymentLedgerName, groupName, "Dr", fy);
        Ledger salesLedger = getOrCreateLedger("Pharmacy Sales Account", "Direct Incomes", "Cr", fy);

        JournalEntry voucher = new JournalEntry();
        voucher.setId(UUID.randomUUID().toString());
        voucher.setVoucherNumber("VOC/SAL/" + sale.getInvoiceNumber());
        voucher.setVoucherType("Sales");
        voucher.setFinancialYear(fy);
        voucher.setNarration(request.source + " Sale Invoice - " + sale.getInvoiceNumber());
        voucher.setSaleId(sale.getId());
        voucher.setDate(sale.getCreatedAt());
        voucher = journalEntryRepository.save(voucher);

        BigDecimal netSales = request.totalAmount.subtract(request.totalTax).setScale(2, RoundingMode.HALF_UP);
        BigDecimal cashReceived = request.totalAmount.add(request.roundOff).setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalDr = BigDecimal.ZERO;
        BigDecimal totalCr = BigDecimal.ZERO;

        // Debit: Payment Ledger (Cash / Bank)
        createJournalLine(voucher, debitLedger, cashReceived, BigDecimal.ZERO);
        debitLedger.setCurrentBalance(debitLedger.getCurrentBalance().add(cashReceived));
        ledgerRepository.save(debitLedger);
        totalDr = totalDr.add(cashReceived);

        // Credit: Sales Ledger
        createJournalLine(voucher, salesLedger, BigDecimal.ZERO, netSales);
        salesLedger.setCurrentBalance(salesLedger.getCurrentBalance().add(netSales));
        ledgerRepository.save(salesLedger);
        totalCr = totalCr.add(netSales);

        // Credit: Output CGST & SGST Ledgers (Tamil Nadu 50:50)
        if (request.totalTax.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal halfTax = request.totalTax.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
            BigDecimal otherHalf = request.totalTax.subtract(halfTax);

            Ledger cgstLedger = getOrCreateLedger("Output CGST Account", "Duties & Taxes", "Cr", fy);
            createJournalLine(voucher, cgstLedger, BigDecimal.ZERO, halfTax);
            cgstLedger.setCurrentBalance(cgstLedger.getCurrentBalance().add(halfTax));
            ledgerRepository.save(cgstLedger);
            totalCr = totalCr.add(halfTax);

            Ledger sgstLedger = getOrCreateLedger("Output SGST Account", "Duties & Taxes", "Cr", fy);
            createJournalLine(voucher, sgstLedger, BigDecimal.ZERO, otherHalf);
            sgstLedger.setCurrentBalance(sgstLedger.getCurrentBalance().add(otherHalf));
            ledgerRepository.save(sgstLedger);
            totalCr = totalCr.add(otherHalf);
        }

        // Round Off Adjustment Line
        if (request.roundOff.compareTo(BigDecimal.ZERO) != 0) {
            Ledger roundLedger = getOrCreateLedger("Round Off Account", "Indirect Expenses", "Dr", fy);
            boolean isDebit = request.roundOff.compareTo(BigDecimal.ZERO) < 0; // Customer paid less -> expense
            BigDecimal absRound = request.roundOff.abs();

            BigDecimal drLine = isDebit ? absRound : BigDecimal.ZERO;
            BigDecimal crLine = isDebit ? BigDecimal.ZERO : absRound;

            createJournalLine(voucher, roundLedger, drLine, crLine);
            roundLedger.setCurrentBalance(roundLedger.getCurrentBalance().add(isDebit ? absRound : absRound.negate()));
            ledgerRepository.save(roundLedger);

            totalDr = totalDr.add(drLine);
            totalCr = totalCr.add(crLine);
        }

        // Critical Financial Check: Ensure balanced double entry
        if (totalDr.compareTo(totalCr) != 0) {
            throw new IllegalStateException(String.format(
                    "CRITICAL DOUBLE-ENTRY ERROR: Sales voucher %s is unbalanced! Total Dr: %s, Total Cr: %s",
                    voucher.getVoucherNumber(), totalDr, totalCr));
        }
    }

    private void createJournalLine(JournalEntry voucher, Ledger ledger, BigDecimal debit, BigDecimal credit) {
        JournalLine line = new JournalLine();
        line.setId(UUID.randomUUID().toString());
        line.setJournalEntry(voucher);
        line.setLedger(ledger);
        line.setDebit(debit);
        line.setCredit(credit);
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
                                g.setNature("Dr".equalsIgnoreCase(balanceType) ? "Asset" : "Income");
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
