package com.tdb.prasadam.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Named PrasadamOrder because "Order" is a reserved word in JPQL. */
@Entity
@Table(name = "orders")
public class PrasadamOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long templeId;
    private String devoteeName;
    private String phone;
    private String collectionCounter;
    private LocalDate collectionDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private OrderStatus status;

    private BigDecimal total;
    private Instant createdAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<OrderLine> lines = new ArrayList<>();

    protected PrasadamOrder() {
        // for JPA
    }

    public PrasadamOrder(Long templeId, String devoteeName, String phone, String collectionCounter,
                         LocalDate collectionDate, Instant createdAt) {
        this.templeId = templeId;
        this.devoteeName = devoteeName;
        this.phone = phone;
        this.collectionCounter = collectionCounter;
        this.collectionDate = collectionDate;
        this.createdAt = createdAt;
        this.status = OrderStatus.PLACED;
        this.total = BigDecimal.ZERO.setScale(2);
    }

    /** Adds a line and its amount, so the total always equals the sum of the lines. */
    public void addLine(Item item, int quantity) {
        OrderLine line = new OrderLine(this, item, quantity);
        lines.add(line);
        total = total.add(line.getLineTotal());
    }

    public Long getId() {
        return id;
    }

    public Long getTempleId() {
        return templeId;
    }

    public String getDevoteeName() {
        return devoteeName;
    }

    public String getPhone() {
        return phone;
    }

    public String getCollectionCounter() {
        return collectionCounter;
    }

    public LocalDate getCollectionDate() {
        return collectionDate;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<OrderLine> getLines() {
        return List.copyOf(lines);
    }
}
