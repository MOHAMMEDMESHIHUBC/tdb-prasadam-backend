package com.tdb.prasadam.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "items")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long templeId;
    private String name;
    private BigDecimal price;
    private boolean active;

    protected Item() {
        // for JPA
    }

    public Item(Long templeId, String name, BigDecimal price, boolean active) {
        this.templeId = templeId;
        update(name, price, active);
    }

    public final void update(String name, BigDecimal price, boolean active) {
        this.name = name;
        // Validation allows at most 2 decimals, so this only pads 100 to 100.00 and never rounds.
        this.price = price.setScale(2, RoundingMode.UNNECESSARY);
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public Long getTempleId() {
        return templeId;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public boolean isActive() {
        return active;
    }
}
