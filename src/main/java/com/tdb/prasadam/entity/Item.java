package com.tdb.prasadam.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long templeId;
    private String name;
    private BigDecimal price;
    private boolean active;
    private Integer dailyLimit;

    public Item(Long templeId, String name, BigDecimal price, boolean active, Integer dailyLimit) {
        this.templeId = templeId;
        update(name, price, active, dailyLimit);
    }

    public final void update(String name, BigDecimal price, boolean active, Integer dailyLimit) {
        this.name = name;
        this.price = price.setScale(2, RoundingMode.UNNECESSARY);
        this.active = active;
        this.dailyLimit = dailyLimit;
    }

    public void removeDailyLimit() {
        this.dailyLimit = null;
    }
}
