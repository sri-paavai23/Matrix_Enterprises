package com.matrixai.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "financialyear")
public class FinancialYear {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "startDate", nullable = false)
    private LocalDateTime startDate;

    @Column(name = "endDate", nullable = false)
    private LocalDateTime endDate;

    @Column(name = "isActive", nullable = false)
    private boolean isActive = false;

    @Column(name = "isClosed", nullable = false)
    private boolean isClosed = false;

    public FinancialYear() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public LocalDateTime getStartDate() { return startDate; }
    public void setStartDate(LocalDateTime startDate) { this.startDate = startDate; }
    public LocalDateTime getEndDate() { return endDate; }
    public void setEndDate(LocalDateTime endDate) { this.endDate = endDate; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    public boolean isClosed() { return isClosed; }
    public void setClosed(boolean closed) { isClosed = closed; }

    // Bridge methods
    public boolean getIsActive() { return isActive; }
    public void setIsActive(boolean a) { this.isActive = a; }
    public boolean getIsClosed() { return isClosed; }
    public void setIsClosed(boolean c) { this.isClosed = c; }
    public void setCode(String code) {}
    public void setStartDate(LocalDate d) { this.startDate = d.atStartOfDay(); }
    public void setEndDate(LocalDate d) { this.endDate = d.atTime(23, 59, 59); }
    public LocalDate getStartDateAsLocalDate() { return startDate != null ? startDate.toLocalDate() : LocalDate.now(); }
    public LocalDate getEndDateAsLocalDate() { return endDate != null ? endDate.toLocalDate() : LocalDate.now(); }
}
