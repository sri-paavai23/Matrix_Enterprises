package com.matrixai.service;

import com.matrixai.entity.*;
import com.matrixai.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class FifoInventoryService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private BatchRepository batchRepository;

    @Autowired
    private StockAdjustmentRepository stockAdjustmentRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired(required = false)
    private com.matrixai.security.UserSession userSession;

    public static class FifoAllocationItem {
        public String batchId;
        public String batchNumber;
        public LocalDateTime expiryDate;
        public int allocatedQty;
        public int availableStock;
        public BigDecimal mrp;
        public BigDecimal purchasePrice;
        public String locationRack;

        public FifoAllocationItem(String batchId, String batchNumber, LocalDateTime expiryDate, int allocatedQty, int availableStock, BigDecimal mrp, BigDecimal purchasePrice, String locationRack) {
            this.batchId = batchId;
            this.batchNumber = batchNumber;
            this.expiryDate = expiryDate;
            this.allocatedQty = allocatedQty;
            this.availableStock = availableStock;
            this.mrp = mrp != null ? mrp.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
            this.purchasePrice = purchasePrice != null ? purchasePrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
            this.locationRack = locationRack;
        }

        public FifoAllocationItem(String batchId, String batchNumber, LocalDateTime expiryDate, int allocatedQty, int availableStock, double mrp, double purchasePrice, String locationRack) {
            this(batchId, batchNumber, expiryDate, allocatedQty, availableStock, BigDecimal.valueOf(mrp), BigDecimal.valueOf(purchasePrice), locationRack);
        }
    }

    public static class FifoAllocationResult {
        public String productId;
        public String productName;
        public int requestedQuantity;
        public int allocatedQuantity;
        public boolean fullyAllocated;
        public List<FifoAllocationItem> allocations = new ArrayList<>();

        public FifoAllocationResult(String productId, String productName, int requestedQuantity) {
            this.productId = productId;
            this.productName = productName;
            this.requestedQuantity = requestedQuantity;
        }
    }

    public static class ExpiryReportItem {
        public String productName;
        public String batchNumber;
        public LocalDate expiryDate;
        public int currentStock;
        public String status;

        public ExpiryReportItem(String productName, String batchNumber, LocalDate expiryDate, int currentStock, String status) {
            this.productName = productName;
            this.batchNumber = batchNumber;
            this.expiryDate = expiryDate;
            this.currentStock = currentStock;
            this.status = status;
        }
    }

    public static class StockValuationItem {
        public String batchId;
        public String productId;
        public String productName;
        public String dosageForm;
        public String category;
        public String batchNumber;
        public LocalDate expiryDate;
        public String rackLocation;
        public int currentStock;
        public BigDecimal purchasePrice;
        public BigDecimal mrp;
        public BigDecimal totalPurchaseValue;
        public BigDecimal totalRetailValue;

        public StockValuationItem(String batchId, String productId, String productName, String dosageForm,
                                  String category, String batchNumber, LocalDate expiryDate, String rackLocation,
                                  int currentStock, BigDecimal purchasePrice, BigDecimal mrp) {
            this.batchId = batchId;
            this.productId = productId;
            this.productName = productName;
            this.dosageForm = dosageForm;
            this.category = category;
            this.batchNumber = batchNumber;
            this.expiryDate = expiryDate;
            this.rackLocation = rackLocation;
            this.currentStock = currentStock;
            this.purchasePrice = purchasePrice;
            this.mrp = mrp;
            this.totalPurchaseValue = purchasePrice.multiply(BigDecimal.valueOf(currentStock)).setScale(2, RoundingMode.HALF_UP);
            this.totalRetailValue = mrp.multiply(BigDecimal.valueOf(currentStock)).setScale(2, RoundingMode.HALF_UP);
        }

        public String getBatchId() { return batchId; }
        public String getProductId() { return productId; }
        public String getProductName() { return productName; }
        public String getDosageForm() { return dosageForm; }
        public String getCategory() { return category; }
        public String getBatchNumber() { return batchNumber; }
        public LocalDate getExpiryDate() { return expiryDate; }
        public String getRackLocation() { return rackLocation; }
        public int getCurrentStock() { return currentStock; }
        public BigDecimal getPurchasePrice() { return purchasePrice; }
        public BigDecimal getMrp() { return mrp; }
        public BigDecimal getTotalPurchaseValue() { return totalPurchaseValue; }
        public BigDecimal getTotalRetailValue() { return totalRetailValue; }
    }

    /**
     * Retrieve active unexpired batches for a product ordered by FEFO.
     */
    @Transactional(readOnly = true)
    public List<Batch> findActiveUnexpiredBatchesFifo(String productId) {
        return batchRepository.findActiveUnexpiredBatchesFifo(productId, LocalDateTime.now());
    }

    /**
     * Reliable FEFO/FIFO Batch Allocation Engine.
     */
    @Transactional(readOnly = true)
    public FifoAllocationResult allocateBatchesFifo(String productId, int requestedQty) {
        if (requestedQty <= 0) {
            throw new IllegalArgumentException("Requested quantity must be greater than zero.");
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));

        LocalDateTime now = LocalDateTime.now();
        List<Batch> batches = batchRepository.findActiveUnexpiredBatchesFifo(productId, now);

        FifoAllocationResult result = new FifoAllocationResult(product.getId(), product.getName(), requestedQty);
        int remainingNeeded = requestedQty;

        for (Batch b : batches) {
            if (remainingNeeded <= 0) break;

            int qtyFromBatch = Math.min(b.getCurrentStock(), remainingNeeded);
            result.allocations.add(new FifoAllocationItem(
                    b.getId(),
                    b.getBatchNumber(),
                    b.getExpiryDate(),
                    qtyFromBatch,
                    b.getCurrentStock(),
                    b.getMrp(),
                    b.getPurchasePrice(),
                    b.getLocationRack()
            ));

            remainingNeeded -= qtyFromBatch;
        }

        result.allocatedQuantity = requestedQty - remainingNeeded;
        result.fullyAllocated = remainingNeeded == 0;

        if (!result.fullyAllocated) {
            throw new IllegalStateException(String.format("INSUFFICIENT STOCK: %s has only %d unexpired unit(s) available. Requested: %d.",
                    product.getName(), result.allocatedQuantity, requestedQty));
        }

        return result;
    }

    /**
     * Expiry report item list
     */
    @Transactional(readOnly = true)
    public List<ExpiryReportItem> getExpiryReport(int thresholdDays) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime thresholdDate = now.plusDays(thresholdDays);

        List<Batch> expiredBatches = batchRepository.findExpiredBatchesWithStock(now);
        List<Batch> nearExpiryBatches = batchRepository.findNearExpiryBatchesWithStock(now, thresholdDate);

        List<ExpiryReportItem> result = new ArrayList<>();
        for (Batch b : expiredBatches) {
            String prodName = (b.getProduct() != null) ? b.getProduct().getName() : "Unknown";
            result.add(new ExpiryReportItem(
                prodName,
                b.getBatchNumber(),
                b.getExpiryDate().toLocalDate(),
                b.getCurrentStock(),
                "EXPIRED"
            ));
        }
        for (Batch b : nearExpiryBatches) {
            String prodName = (b.getProduct() != null) ? b.getProduct().getName() : "Unknown";
            result.add(new ExpiryReportItem(
                prodName,
                b.getBatchNumber(),
                b.getExpiryDate().toLocalDate(),
                b.getCurrentStock(),
                "NEAR EXPIRY (" + java.time.temporal.ChronoUnit.DAYS.between(now.toLocalDate(), b.getExpiryDate().toLocalDate()) + "d)"
            ));
        }

        return result;
    }

    /**
     * Stock valuation list
     */
    @Transactional(readOnly = true)
    public List<StockValuationItem> getStockValuationSummary() {
        List<Batch> allBatches = batchRepository.findAllWithProduct();
        List<StockValuationItem> items = new ArrayList<>();
        boolean canViewCosts = userSession == null || userSession.canViewPurchaseCost();

        for (Batch b : allBatches) {
            Product p = b.getProduct();
            String prodName = p != null ? p.getName() : "Unknown";
            String form = p != null ? p.getForm() : "TABLET";
            String cat = p != null ? p.getCategory() : "General";

            BigDecimal buyRate = canViewCosts ? (b.getPurchasePrice() != null ? b.getPurchasePrice() : BigDecimal.ZERO) : BigDecimal.ZERO;

            items.add(new StockValuationItem(
                b.getId(),
                p != null ? p.getId() : "",
                prodName,
                form,
                cat,
                b.getBatchNumber(),
                b.getExpiryDate() != null ? b.getExpiryDate().toLocalDate() : null,
                b.getLocationRack() != null ? b.getLocationRack() : "-",
                b.getCurrentStock(),
                buyRate,
                b.getMrp() != null ? b.getMrp() : BigDecimal.ZERO
            ));
        }

        return items;
    }

    /**
     * Overload for UI controllers
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public boolean adjustStock(String batchId, int quantityDelta, String reason, String notes, String userId) {
        String type = quantityDelta < 0 ? "Reduction" : "Addition";
        int absQty = Math.abs(quantityDelta);
        return adjustStock(batchId, absQty, type, reason + (notes != null ? " - " + notes : ""), userId, "Staff", "USER");
    }

    /**
     * Adjusts batch stock with atomic decrements, audit logs, and negative stock guards.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public boolean adjustStock(String batchId, int quantity, String type, String reason, String actorId, String actorName, String actorRole) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Adjustment quantity must be greater than zero.");
        }

        Batch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new IllegalArgumentException("Batch not found: " + batchId));

        if ("Reduction".equalsIgnoreCase(type)) {
            int updated = batchRepository.atomicStockDecrement(batchId, quantity);
            if (updated == 0) {
                throw new IllegalStateException("Insufficient stock to reduce. Current stock is less than " + quantity);
            }
        } else {
            batchRepository.atomicStockIncrement(batchId, quantity);
        }

        StockAdjustment adjustment = new StockAdjustment();
        adjustment.setId(UUID.randomUUID().toString());
        adjustment.setBatch(batch);
        adjustment.setType(type);
        adjustment.setReason(reason);
        adjustment.setQuantity(quantity);
        adjustment.setCreatedAt(LocalDateTime.now());
        stockAdjustmentRepository.save(adjustment);

        AuditLog audit = new AuditLog();
        audit.setId(UUID.randomUUID().toString());
        audit.setAction("STOCK_ADJUSTMENT");
        audit.setEntityType("BATCH");
        audit.setEntityId(batchId);
        audit.setActorId(actorId);
        audit.setActorName(actorName);
        audit.setActorRole(actorRole);
        audit.setReason(reason);
        audit.setDetails(String.format("{\"batchNumber\":\"%s\",\"type\":\"%s\",\"qty\":%d}", batch.getBatchNumber(), type, quantity));
        audit.setTimestamp(LocalDateTime.now());
        auditLogRepository.save(audit);

        return true;
    }
}
