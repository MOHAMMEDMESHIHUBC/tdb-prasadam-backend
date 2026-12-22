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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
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
    @BatchSize(size = 100)
    private List<OrderLine> lines = new ArrayList<>();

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

    public void addLine(Item item, int quantity) {
        OrderLine line = new OrderLine(this, item, quantity);
        lines.add(line);
        total = total.add(line.getLineTotal());
    }

    public List<OrderLine> getLines() {
        return List.copyOf(lines);
    }
}
