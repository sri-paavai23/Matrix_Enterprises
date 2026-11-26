package com.matrixai.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "product")
public class Product {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "manufacturer", nullable = false)
    private String manufacturer;

    @Column(name = "category", nullable = false)
    private String category;

    @Column(name = "form", nullable = false)
    private String form = "TABLET";

    @Column(name = "hsnCode", nullable = false)
    private String hsnCode;

    @Column(name = "taxRate", nullable = false)
    private Double taxRate = 12.0;

    @Column(name = "isPrescriptionRequired", nullable = false)
    private boolean isPrescriptionRequired = false;

    @Column(name = "scheduleH1", nullable = false)
    private boolean scheduleH1 = false;

    @Column(name = "packSize", nullable = false)
    private int packSize = 1;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Batch> batches = new ArrayList<>();

    public Product() {}

    public Product(String id, String name, String manufacturer, String category, String form, String hsnCode, Double taxRate, boolean isPrescriptionRequired, boolean scheduleH1, int packSize) {
        this.id = id;
        this.name = name;
        this.manufacturer = manufacturer;
        this.category = category;
        this.form = form;
        this.hsnCode = hsnCode;
        this.taxRate = taxRate;
        this.isPrescriptionRequired = isPrescriptionRequired;
        this.scheduleH1 = scheduleH1;
        this.packSize = packSize;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getManufacturer() { return manufacturer; }
    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getForm() { return form; }
    public void setForm(String form) { this.form = form; }
    public String getHsnCode() { return hsnCode; }
    public void setHsnCode(String hsnCode) { this.hsnCode = hsnCode; }
    public Double getTaxRate() { return taxRate; }
    public void setTaxRate(Double taxRate) { this.taxRate = taxRate; }
    public boolean isPrescriptionRequired() { return isPrescriptionRequired; }
    public void setPrescriptionRequired(boolean prescriptionRequired) { isPrescriptionRequired = prescriptionRequired; }
    public boolean isScheduleH1() { return scheduleH1; }
    public void setScheduleH1(boolean scheduleH1) { this.scheduleH1 = scheduleH1; }
    public int getPackSize() { return packSize; }
    public void setPackSize(int packSize) { this.packSize = packSize; }
    public List<Batch> getBatches() { return batches; }
    public void setBatches(List<Batch> batches) { this.batches = batches; }

    // Bridge methods
    public String getDosageForm() { return form; }
    public void setDosageForm(String f) { this.form = f; }
    public String getGenericName() { return name; }
    public void setGenericName(String g) { /* stored in name */ }
    public BigDecimal getGstRate() { return BigDecimal.valueOf(taxRate != null ? taxRate : 12.0); }
    public void setGstRate(BigDecimal r) { this.taxRate = r != null ? r.doubleValue() : 12.0; }
    public boolean getIsScheduleH1() { return scheduleH1; }
    public void setIsScheduleH1(boolean h1) { this.scheduleH1 = h1; }
    public boolean getIsActive() { return true; }
    public void setIsActive(boolean a) {}
    public void setCreatedAt(LocalDateTime t) {}
    public void setUpdatedAt(LocalDateTime t) {}
}
