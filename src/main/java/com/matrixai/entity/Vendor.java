package com.matrixai.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "vendor", indexes = {
    @Index(name = "Vendor_ledgerId_idx", columnList = "ledgerId")
})
public class Vendor {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @Column(name = "companyName", nullable = false)
    private String companyName;

    @Column(name = "contactPerson", nullable = false)
    private String contactPerson;

    @Column(name = "phone", nullable = false)
    private String phone;

    @Column(name = "gstin", nullable = false)
    private String gstin;

    @Column(name = "email")
    private String email;

    @Column(name = "address")
    private String address;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ledgerId")
    private Ledger ledger;

    @Transient
    private LocalDateTime createdAt = LocalDateTime.now();

    public Vendor() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getGstin() { return gstin; }
    public void setGstin(String gstin) { this.gstin = gstin; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public Ledger getLedger() { return ledger; }
    public void setLedger(Ledger ledger) { this.ledger = ledger; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
