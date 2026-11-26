package com.matrixai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "saleitem", indexes = {
    @Index(name = "SaleItem_saleId_idx", columnList = "saleId"),
    @Index(name = "SaleItem_batchId_idx", columnList = "batchId")
})
public class SaleItem {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "saleId", nullable = false)
    private Sale sale;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "batchId", nullable = false)
    private Batch batch;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "unitPrice", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(name = "unitPurchasePrice", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPurchasePrice = BigDecimal.ZERO;

    public SaleItem() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Sale getSale() { return sale; }
    public void setSale(Sale sale) { this.sale = sale; }
    public Batch getBatch() { return batch; }
    public void setBatch(Batch batch) { this.batch = batch; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public BigDecimal getUnitPrice() { return unitPrice != null ? unitPrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice != null ? unitPrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setUnitPrice(double unitPrice) { setUnitPrice(BigDecimal.valueOf(unitPrice)); }

    public BigDecimal getUnitPurchasePrice() { return unitPurchasePrice != null ? unitPurchasePrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setUnitPurchasePrice(BigDecimal unitPurchasePrice) { this.unitPurchasePrice = unitPurchasePrice != null ? unitPurchasePrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setUnitPurchasePrice(double unitPurchasePrice) { setUnitPurchasePrice(BigDecimal.valueOf(unitPurchasePrice)); }

    // Bridge methods
    public Product getProduct() { return batch != null ? batch.getProduct() : null; }
    public BigDecimal getTaxableAmount() {
        return getUnitPrice().multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }
    public BigDecimal getGstRate() {
        return (getProduct() != null) ? getProduct().getGstRate() : BigDecimal.valueOf(12.0);
    }
    public BigDecimal getCgst() {
        BigDecimal rate = getGstRate().divide(BigDecimal.valueOf(200), 4, RoundingMode.HALF_UP);
        return getTaxableAmount().multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }
    public BigDecimal getSgst() { return getCgst(); }
    public BigDecimal getIgst() { return BigDecimal.ZERO; }
    public BigDecimal getTotalAmount() { return getTaxableAmount().add(getCgst()).add(getSgst()); }
    public BigDecimal getUnitPriceBigDecimal() { return getUnitPrice(); }
}
