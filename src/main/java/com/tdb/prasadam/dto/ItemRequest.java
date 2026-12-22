package com.tdb.prasadam.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Creates or updates an item. If active is left out, a new item is active and an existing item keeps its flag.
 * The price cap (99,999.99), 1,000 per line and 50 lines together keep any order total within DECIMAL(12,2).
 */
public record ItemRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull @DecimalMin("0.01") @Digits(integer = 5, fraction = 2) BigDecimal price,
        Boolean active) {
}
