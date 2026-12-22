package com.tdb.prasadam.dto;

import java.math.BigDecimal;

public record ItemCollection(Long itemId, String itemName, Long quantity, BigDecimal amount) {
}
