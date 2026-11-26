package com.matrixai.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "businesssettings")
public class BusinessSettings {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id = "1";

    @Column(name = "pharmacyName", nullable = false)
    private String pharmacyName = "SHREE VELAMMAL PHARMACY";

    @Column(name = "dlNumber", nullable = false)
    private String dlNumber = "TN-MD-20B-12345";

    @Column(name = "dlNumber2", nullable = false)
    private String dlNumber2 = "TN-MD-21B-67890";

    @Column(name = "gstin", nullable = false)
    private String gstin = "33AABCU9603R1ZM";

    @Column(name = "contactInfo", nullable = false)
    private String contactInfo = "14, Sannathi Street, Madurai - 625001";

    @Column(name = "ownerDetails", nullable = false)
    private String ownerDetails = "0452-2345678";

    @Column(name = "updatedAt", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public BusinessSettings() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPharmacyName() { return pharmacyName; }
    public void setPharmacyName(String pharmacyName) { this.pharmacyName = pharmacyName; }
    public String getDlNumber() { return dlNumber; }
    public void setDlNumber(String dlNumber) { this.dlNumber = dlNumber; }
    public String getDlNumber2() { return dlNumber2; }
    public void setDlNumber2(String dlNumber2) { this.dlNumber2 = dlNumber2; }
    public String getGstin() { return gstin; }
    public void setGstin(String gstin) { this.gstin = gstin; }
    public String getContactInfo() { return contactInfo; }
    public void setContactInfo(String contactInfo) { this.contactInfo = contactInfo; }
    public String getOwnerDetails() { return ownerDetails; }
    public void setOwnerDetails(String ownerDetails) { this.ownerDetails = ownerDetails; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    // Bridge methods
    public String getName() { return pharmacyName; }
    public void setName(String name) { this.pharmacyName = name; }
    public String getDl20b() { return dlNumber; }
    public void setDl20b(String d) { this.dlNumber = d; }
    public String getDl21b() { return dlNumber2; }
    public void setDl21b(String d) { this.dlNumber2 = d; }
    public String getAddress() { return contactInfo; }
    public void setAddress(String a) { this.contactInfo = a; }
    public String getPhone() { return ownerDetails; }
    public void setPhone(String p) { this.ownerDetails = p; }
    public void setCreatedAt(LocalDateTime t) {}
}
