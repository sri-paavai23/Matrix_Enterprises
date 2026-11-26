package com.matrixai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "counter_sale_items", indexes = {
    @Index(name = "CounterSaleItem_counterSaleId_idx", columnList = "counterSaleId"),
    @Index(name = "CounterSaleItem_batchId_idx", columnList = "batchId")
})
public class CounterSaleItem {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "counterSaleId", nullable = false)
    private CounterSale counterSale;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "batchId", nullable = false)
    private Batch batch;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "unitPrice", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(name = "unitPurchasePrice", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPurchasePrice = BigDecimal.ZERO;

    public CounterSaleItem() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public CounterSale getCounterSale() { return counterSale; }
    public void setCounterSale(CounterSale counterSale) { this.counterSale = counterSale; }

    public Batch getBatch() { return batch; }
    public void setBatch(Batch batch) { this.batch = batch; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public BigDecimal getUnitPrice() { return unitPrice != null ? unitPrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice != null ? unitPrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }

    public BigDecimal getUnitPurchasePrice() { return unitPurchasePrice != null ? unitPurchasePrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }
    public void setUnitPurchasePrice(BigDecimal unitPurchasePrice) { this.unitPurchasePrice = unitPurchasePrice != null ? unitPurchasePrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO; }

    public Product getProduct() { return batch != null ? batch.getProduct() : null; }
    public BigDecimal getTotalAmount() { return getUnitPrice().multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP); }
}
