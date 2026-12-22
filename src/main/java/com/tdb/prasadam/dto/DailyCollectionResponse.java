package com.tdb.prasadam.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DailyCollectionResponse(Long templeId, LocalDate date, BigDecimal totalAmount,
                                      List<ItemCollection> items) {
}
