package com.tdb.prasadam.dto;

import com.tdb.prasadam.entity.Item;

import java.math.BigDecimal;

public record ItemResponse(Long id, Long templeId, String name, BigDecimal price, boolean active,
                           Integer dailyLimit) {

    public static ItemResponse from(Item item) {
        return new ItemResponse(item.getId(), item.getTempleId(), item.getName(), item.getPrice(), item.isActive(),
                item.getDailyLimit());
    }
}
