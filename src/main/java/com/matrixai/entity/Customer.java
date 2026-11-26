package com.matrixai.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "customer", indexes = {
    @Index(name = "Customer_ledgerId_idx", columnList = "ledgerId"),
    @Index(name = "idx_customer_phone", columnList = "phone")
})
public class Customer {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "phone")
    private String phone;

    @Column(name = "address")
    private String address;

    @Column(name = "gstin")
    private String gstin;

    @Column(name = "isSeniorCitizen", nullable = false)
    private boolean isSeniorCitizen = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ledgerId")
    private Ledger ledger;

    @Transient
    private java.time.LocalDateTime createdAt = java.time.LocalDateTime.now();

    public Customer() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getGstin() { return gstin; }
    public void setGstin(String gstin) { this.gstin = gstin; }
    public boolean isSeniorCitizen() { return isSeniorCitizen; }
    public void setSeniorCitizen(boolean seniorCitizen) { isSeniorCitizen = seniorCitizen; }
    public Ledger getLedger() { return ledger; }
    public void setLedger(Ledger ledger) { this.ledger = ledger; }
    public java.time.LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.LocalDateTime createdAt) { this.createdAt = createdAt; }
}

