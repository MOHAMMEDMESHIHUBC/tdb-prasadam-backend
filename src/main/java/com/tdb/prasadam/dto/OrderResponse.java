package com.tdb.prasadam.dto;

import com.tdb.prasadam.entity.OrderStatus;
import com.tdb.prasadam.entity.PrasadamOrder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record OrderResponse(
        Long id,
        Long templeId,
        String devoteeName,
        String phone,
        String collectionCounter,
        LocalDate collectionDate,
        OrderStatus status,
        BigDecimal total,
        Instant createdAt,
        List<OrderLineResponse> lines) {

    public static OrderResponse from(PrasadamOrder order) {
        return new OrderResponse(order.getId(), order.getTempleId(), order.getDevoteeName(), order.getPhone(),
                order.getCollectionCounter(), order.getCollectionDate(), order.getStatus(), order.getTotal(),
                order.getCreatedAt(), order.getLines().stream().map(OrderLineResponse::from).toList());
    }
}
