package com.matrixai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "purchaseitem", indexes = {
    @Index(name = "PurchaseItem_purchaseId_idx", columnList = "purchaseId"),
    @Index(name = "PurchaseItem_batchId_idx", columnList = "batchId")
})
public class PurchaseItem {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchaseId", nullable = false)
    private Purchase purchase;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "batchId", nullable = false)
    private Batch batch;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "purchasePrice", nullable = false, precision = 12, scale = 2)
    private BigDecimal purchasePrice = BigDecimal.ZERO;

    public PurchaseItem() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Purchase getPurchase() { return purchase; }
    public void setPurchase(Purchase purchase) { this.purchase = purchase; }
    public Batch getBatch() { return batch; }
    public void setBatch(Batch batch) { this.batch = batch; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public BigDecimal getPurchasePrice() { return purchasePrice != null ? purchasePrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setPurchasePrice(BigDecimal purchasePrice) { this.purchasePrice = purchasePrice != null ? purchasePrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setPurchasePrice(double purchasePrice) { setPurchasePrice(BigDecimal.valueOf(purchasePrice)); }

    public BigDecimal getTotalCost() {
        return getPurchasePrice().multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }
}
