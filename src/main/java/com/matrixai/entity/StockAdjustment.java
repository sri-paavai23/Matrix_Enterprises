package com.matrixai.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "stockadjustment", indexes = {
    @Index(name = "StockAdjustment_batchId_idx", columnList = "batchId")
})
public class StockAdjustment {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batchId", nullable = false)
    private Batch batch;

    @Column(name = "type", nullable = false)
    private String type; // "Addition" or "Reduction"

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "createdAt", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public StockAdjustment() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Batch getBatch() { return batch; }
    public void setBatch(Batch batch) { this.batch = batch; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

