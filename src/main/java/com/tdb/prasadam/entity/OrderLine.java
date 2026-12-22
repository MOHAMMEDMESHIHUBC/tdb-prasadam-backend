package com.tdb.prasadam.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** One item in an order. Name and price are copied from the item so the order keeps what the devotee agreed to. */
@Entity
@Table(name = "order_lines")
public class OrderLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private PrasadamOrder order;

    private Long itemId;
    private String itemName;
    private BigDecimal unitPrice;
    private int quantity;
    private BigDecimal lineTotal;

    protected OrderLine() {
        // for JPA
    }

    OrderLine(PrasadamOrder order, Item item, int quantity) {
        this.order = order;
        this.itemId = item.getId();
        this.itemName = item.getName();
        this.unitPrice = item.getPrice();
        this.quantity = quantity;
        this.lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public Long getItemId() {
        return itemId;
    }

    public String getItemName() {
        return itemName;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }
}
