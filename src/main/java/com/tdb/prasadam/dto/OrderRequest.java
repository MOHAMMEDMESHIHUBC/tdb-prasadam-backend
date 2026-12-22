package com.tdb.prasadam.dto;

import com.tdb.prasadam.service.PhoneNumbers;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/** There is no total here on purpose: the server calculates it, and one sent by a client is ignored. */
public record OrderRequest(
        @NotBlank @Size(max = 100) String devoteeName,
        @NotNull @Pattern(regexp = PhoneNumbers.PATTERN, message = PhoneNumbers.MESSAGE) String phone,
        @NotBlank @Size(max = 50) String collectionCounter,
        @NotNull LocalDate collectionDate,
        @NotEmpty @Size(max = 50) List<@NotNull @Valid OrderLineRequest> lines) {
}
