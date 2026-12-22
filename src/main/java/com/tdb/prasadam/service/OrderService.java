package com.tdb.prasadam.service;

import com.tdb.prasadam.dto.OrderLineRequest;
import com.tdb.prasadam.dto.OrderRequest;
import com.tdb.prasadam.dto.OrderResponse;
import com.tdb.prasadam.dto.PhoneNumbers;
import com.tdb.prasadam.entity.Item;
import com.tdb.prasadam.entity.PrasadamOrder;
import com.tdb.prasadam.exception.ApiException;
import com.tdb.prasadam.repository.ItemRepository;
import com.tdb.prasadam.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final ItemRepository items;
    private final TempleService temples;
    private final Clock clock;

    public OrderService(OrderRepository orders, ItemRepository items, TempleService temples, Clock clock) {
        this.orders = orders;
        this.items = items;
        this.temples = temples;
        this.clock = clock;
    }

    @Transactional
    public OrderResponse place(Long templeId, OrderRequest request) {
        temples.requireTemple(templeId);
        requireNotInPast(request.collectionDate());
        Map<Long, Item> itemsById = loadOrderableItems(templeId, request.lines());

        // The column keeps microseconds; truncate here so placing and reading an order show the same time.
        PrasadamOrder order = new PrasadamOrder(templeId, request.devoteeName().trim(),
                PhoneNumbers.normalise(request.phone()), request.collectionCounter().trim(),
                request.collectionDate(), clock.instant().truncatedTo(ChronoUnit.MICROS));
        for (OrderLineRequest line : request.lines()) {
            order.addLine(itemsById.get(line.itemId()), line.quantity());
        }
        return OrderResponse.from(orders.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long orderId) {
        return orders.findById(orderId)
                .map(OrderResponse::from)
                .orElseThrow(() -> ApiException.notFound("Order " + orderId + " not found"));
    }

    /** The clock runs in IST, so an order at 00:15 IST can't be for the day that has just ended. */
    private void requireNotInPast(LocalDate collectionDate) {
        if (collectionDate.isBefore(LocalDate.now(clock))) {
            throw ApiException.badRequest("collectionDate " + collectionDate + " is in the past");
        }
    }

    private Map<Long, Item> loadOrderableItems(Long templeId, List<OrderLineRequest> lines) {
        Set<Long> ids = new HashSet<>();
        for (OrderLineRequest line : lines) {
            if (!ids.add(line.itemId())) {
                throw ApiException.badRequest("Item " + line.itemId() + " appears more than once; combine the quantities");
            }
        }
        Map<Long, Item> found = items.findByTempleIdAndIdIn(templeId, ids).stream()
                .collect(Collectors.toMap(Item::getId, Function.identity()));
        for (OrderLineRequest line : lines) {
            Item item = found.get(line.itemId());
            if (item == null) {
                throw ApiException.notFound("Item " + line.itemId() + " not found in temple " + templeId);
            }
            if (!item.isActive()) {
                throw ApiException.conflict("Item " + item.getName() + " is not available for ordering");
            }
        }
        return found;
    }
}
