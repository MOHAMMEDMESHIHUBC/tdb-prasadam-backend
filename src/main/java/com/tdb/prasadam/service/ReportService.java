package com.tdb.prasadam.service;

import com.tdb.prasadam.dto.DailyCollectionResponse;
import com.tdb.prasadam.dto.ItemCollection;
import com.tdb.prasadam.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class ReportService {

    private final OrderRepository orders;
    private final TempleService temples;
    private final Clock clock;

    public ReportService(OrderRepository orders, TempleService temples, Clock clock) {
        this.orders = orders;
        this.temples = temples;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DailyCollectionResponse dailyCollection(Long templeId, LocalDate date) {
        temples.requireTemple(templeId);
        Instant dayStart = date.atStartOfDay(clock.getZone()).toInstant();
        Instant nextDayStart = date.plusDays(1).atStartOfDay(clock.getZone()).toInstant();
        List<ItemCollection> items = orders.sumPlacedBetween(templeId, dayStart, nextDayStart);
        BigDecimal total = items.stream().map(ItemCollection::amount).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        return new DailyCollectionResponse(templeId, date, total, items);
    }
}
