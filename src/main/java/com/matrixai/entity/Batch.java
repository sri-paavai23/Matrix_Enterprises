package com.matrixai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "batch", indexes = {
    @Index(name = "Batch_productId_idx", columnList = "productId"),
    @Index(name = "idx_batch_prod_num", columnList = "productId, batchNumber"),
    @Index(name = "idx_batch_expiry", columnList = "expiryDate")
})
public class Batch {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "productId", nullable = false)
    private Product product;

    @Column(name = "batchNumber", nullable = false)
    private String batchNumber;

    @Column(name = "expiryDate", nullable = false)
    private LocalDateTime expiryDate;

    @Column(name = "mrp", nullable = false, precision = 12, scale = 2)
    private BigDecimal mrp = BigDecimal.ZERO;

    @Column(name = "purchasePrice", nullable = false, precision = 12, scale = 2)
    private BigDecimal purchasePrice = BigDecimal.ZERO;

    @Column(name = "currentStock", nullable = false)
    private int currentStock;

    @Column(name = "locationRack")
    private String locationRack;

    @Column(name = "createdAt", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updatedAt", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Batch() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }
    public LocalDateTime getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDateTime expiryDate) { this.expiryDate = expiryDate; }

    public BigDecimal getMrp() { return mrp != null ? mrp.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setMrp(BigDecimal mrp) { this.mrp = mrp != null ? mrp.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setMrp(double mrp) { setMrp(BigDecimal.valueOf(mrp)); }

    public BigDecimal getPurchasePrice() { return purchasePrice != null ? purchasePrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setPurchasePrice(BigDecimal purchasePrice) { this.purchasePrice = purchasePrice != null ? purchasePrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setPurchasePrice(double purchasePrice) { setPurchasePrice(BigDecimal.valueOf(purchasePrice)); }

    public int getCurrentStock() { return currentStock; }
    public void setCurrentStock(int currentStock) { this.currentStock = currentStock; }
    public String getLocationRack() { return locationRack; }
    public void setLocationRack(String locationRack) { this.locationRack = locationRack; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    // Bridge methods
    public String getRackLocation() { return locationRack != null ? locationRack : "-"; }
    public void setRackLocation(String r) { this.locationRack = r; }
    public LocalDate getExpiryDateLocalDate() { return expiryDate != null ? expiryDate.toLocalDate() : null; }
    public BigDecimal getMrpBigDecimal() { return getMrp(); }
    public BigDecimal getPurchasePriceBigDecimal() { return getPurchasePrice(); }
}
