package com.matrixai.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "subscription", indexes = {
    @Index(name = "Subscription_customerId_idx", columnList = "customerId")
})
public class Subscription {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customerId", nullable = false)
    private Customer customer;

    @Column(name = "medicines", nullable = false)
    private String medicines;

    @Column(name = "frequencyDays", nullable = false)
    private int frequencyDays = 30;

    @Column(name = "nextDeliveryDate", nullable = false)
    private LocalDateTime nextDeliveryDate;

    @Column(name = "deliveryStatus", nullable = false)
    private String deliveryStatus = "Pending";

    @Column(name = "isActive", nullable = false)
    private boolean isActive = true;

    @Column(name = "createdAt", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Subscription() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    public String getMedicines() { return medicines; }
    public void setMedicines(String medicines) { this.medicines = medicines; }
    public int getFrequencyDays() { return frequencyDays; }
    public void setFrequencyDays(int frequencyDays) { this.frequencyDays = frequencyDays; }
    public LocalDateTime getNextDeliveryDate() { return nextDeliveryDate; }
    public void setNextDeliveryDate(LocalDateTime nextDeliveryDate) { this.nextDeliveryDate = nextDeliveryDate; }
    public String getDeliveryStatus() { return deliveryStatus; }
    public void setDeliveryStatus(String deliveryStatus) { this.deliveryStatus = deliveryStatus; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

