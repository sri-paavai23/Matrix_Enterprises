package com.matrixai.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "user")
public class User {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "pinCode", nullable = false)
    private String pinCode;

    @Column(name = "role", nullable = false)
    private String role; // "ADMIN", "CASHIER", "ACCOUNTANT", "REVIEWER"

    @Column(name = "isActive", nullable = false)
    private boolean isActive = true;

    @Column(name = "createdAt", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public User() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPinCode() { return pinCode; }
    public void setPinCode(String pinCode) { this.pinCode = pinCode; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    // Bridge methods
    public boolean getIsActive() { return isActive; }
    public void setIsActive(boolean a) { this.isActive = a; }
    public String getPasswordHash() { return pinCode; }
    public void setPasswordHash(String p) { this.pinCode = p; }
    public void setUpdatedAt(LocalDateTime t) {}
}
