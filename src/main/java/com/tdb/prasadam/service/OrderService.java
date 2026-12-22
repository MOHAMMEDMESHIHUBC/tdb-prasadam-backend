package com.tdb.prasadam.service;

import com.tdb.prasadam.dto.OrderLineRequest;
import com.tdb.prasadam.dto.OrderRequest;
import com.tdb.prasadam.dto.OrderResponse;
import com.tdb.prasadam.dto.OrderSearchRequest;
import com.tdb.prasadam.dto.PageResponse;
import com.tdb.prasadam.dto.PhoneNumbers;
import com.tdb.prasadam.entity.Item;
import com.tdb.prasadam.entity.OrderLine;
import com.tdb.prasadam.entity.OrderStatus;
import com.tdb.prasadam.entity.PrasadamOrder;
import com.tdb.prasadam.exception.ApiException;
import com.tdb.prasadam.repository.DailyUsageRepository;
import com.tdb.prasadam.repository.ItemRepository;
import com.tdb.prasadam.repository.OrderRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.tdb.prasadam.repository.OrderSpecifications.matching;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final ItemRepository items;
    private final TempleService temples;
    private final DailyUsageRepository dailyUsage;
    private final Clock clock;

    public OrderService(OrderRepository orders, ItemRepository items, TempleService temples,
                        DailyUsageRepository dailyUsage, Clock clock) {
        this.orders = orders;
        this.items = items;
        this.temples = temples;
        this.dailyUsage = dailyUsage;
        this.clock = clock;
    }

    @Transactional
    public OrderResponse place(Long templeId, OrderRequest request) {
        temples.requireTemple(templeId);
        requireNotInPast(request.collectionDate());
        Map<Long, Item> itemsById = loadOrderableItems(templeId, request.lines());

        PrasadamOrder order = new PrasadamOrder(templeId, request.devoteeName().trim(),
                PhoneNumbers.normalise(request.phone()), request.collectionCounter().trim(),
                request.collectionDate(), clock.instant().truncatedTo(ChronoUnit.MICROS));
        for (OrderLineRequest line : request.lines()) {
            order.addLine(itemsById.get(line.itemId()), line.quantity());
        }
        reserveDailyLimits(order);
        return OrderResponse.from(orders.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long orderId) {
        return OrderResponse.from(find(orderId));
    }

    @Transactional
    public OrderResponse cancel(Long orderId) {
        PrasadamOrder order = find(orderId);
        if (order.getStatus() == OrderStatus.PLACED && order.getCollectionDate().isBefore(LocalDate.now(clock))) {
            throw ApiException.conflict("Order " + orderId + " can't be cancelled after its collection date "
                    + order.getCollectionDate());
        }
        List<OrderLine> lines = linesInItemOrder(order);
        if (orders.cancelIfPlaced(orderId) == 1) {
            for (OrderLine line : lines) {
                dailyUsage.release(line.getItemId(), order.getCollectionDate(), line.getQuantity());
            }
        }
        return OrderResponse.from(find(orderId));
    }

    private PrasadamOrder find(Long orderId) {
        return orders.findById(orderId)
                .orElseThrow(() -> ApiException.notFound("Order " + orderId + " not found"));
    }

    private static List<OrderLine> linesInItemOrder(PrasadamOrder order) {
        return order.getLines().stream().sorted(Comparator.comparing(OrderLine::getItemId)).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> search(Long templeId, OrderSearchRequest request) {
        temples.requireTemple(templeId);
        String phone = request.phone() == null ? null : PhoneNumbers.normalise(request.phone());
        PageRequest page = PageRequest.of(request.page() - 1, request.size(), oldestFirstInIndexOrder(request));
        return PageResponse.from(
                orders.findAll(matching(templeId, request.collectionDate(), request.status(), phone), page),
                OrderResponse::from);
    }

    private static Sort oldestFirstInIndexOrder(OrderSearchRequest request) {
        List<String> columns = new ArrayList<>(List.of("templeId"));
        if (request.collectionDate() != null) {
            columns.add("collectionDate");
        }
        if (request.status() != null) {
            columns.add("status");
        }
        if (request.phone() != null) {
            columns.add("phone");
        }
        columns.add("id");
        return Sort.by(columns.toArray(String[]::new));
    }

    private void reserveDailyLimits(PrasadamOrder order) {
        for (OrderLine line : linesInItemOrder(order)) {
            if (!dailyUsage.reserve(line.getItemId(), order.getCollectionDate(), line.getQuantity())) {
                long left = dailyUsage.remaining(line.getItemId(), order.getCollectionDate());
                throw ApiException.conflict(line.getItemName() + " has " + (left == 0 ? "none" : "only " + left)
                        + " left for " + order.getCollectionDate() + " under its daily limit");
            }
        }
    }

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
