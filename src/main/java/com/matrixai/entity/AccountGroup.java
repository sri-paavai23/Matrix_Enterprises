package com.matrixai.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "accountgroup")
public class AccountGroup {

    @Id
    @Column(name = "id", length = 191, nullable = false)
    private String id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "nature", nullable = false)
    private String nature;

    @OneToMany(mappedBy = "accountGroup", fetch = FetchType.LAZY)
    private List<Ledger> ledgers = new ArrayList<>();

    public AccountGroup() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getNature() { return nature; }
    public void setNature(String nature) { this.nature = nature; }
    public List<Ledger> getLedgers() { return ledgers; }
    public void setLedgers(List<Ledger> ledgers) { this.ledgers = ledgers; }
}

