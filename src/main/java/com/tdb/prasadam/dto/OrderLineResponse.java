package com.tdb.prasadam.dto;

import com.tdb.prasadam.entity.OrderLine;

import java.math.BigDecimal;

public record OrderLineResponse(Long itemId, String itemName, BigDecimal unitPrice, int quantity,
                                BigDecimal lineTotal) {

    public static OrderLineResponse from(OrderLine line) {
        return new OrderLineResponse(line.getItemId(), line.getItemName(), line.getUnitPrice(), line.getQuantity(),
                line.getLineTotal());
    }
}
