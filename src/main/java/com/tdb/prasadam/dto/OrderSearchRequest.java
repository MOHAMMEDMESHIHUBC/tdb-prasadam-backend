package com.tdb.prasadam.dto;

import com.tdb.prasadam.entity.OrderStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public record OrderSearchRequest(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate collectionDate,
        OrderStatus status,
        @Pattern(regexp = PhoneNumbers.PATTERN, message = PhoneNumbers.MESSAGE) String phone,
        @Min(1) @Max(1_000_000) Integer page,
        @Min(1) @Max(100) Integer size) {

    private static final int DEFAULT_SIZE = 20;

    public OrderSearchRequest {
        phone = phone == null || phone.isBlank() ? null : restoreUnencodedPlus(phone);
        page = page == null ? 1 : page;
        size = size == null ? DEFAULT_SIZE : size;
    }

    private static String restoreUnencodedPlus(String phone) {
        return phone.startsWith(" ") ? "+" + phone.substring(1) : phone;
    }
}
