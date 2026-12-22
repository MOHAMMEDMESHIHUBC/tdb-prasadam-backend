package com.tdb.prasadam.repository;

import com.tdb.prasadam.entity.OrderStatus;
import com.tdb.prasadam.entity.PrasadamOrder;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class OrderSpecifications {

    private OrderSpecifications() {
    }

    public static Specification<PrasadamOrder> matching(Long templeId, LocalDate collectionDate, OrderStatus status,
                                                        String phone) {
        return (order, query, builder) -> {
            List<Predicate> filters = new ArrayList<>();
            filters.add(builder.equal(order.get("templeId"), templeId));
            if (collectionDate != null) {
                filters.add(builder.equal(order.get("collectionDate"), collectionDate));
            }
            if (status != null) {
                filters.add(builder.equal(order.get("status"), status));
            }
            if (phone != null) {
                filters.add(builder.equal(order.get("phone"), phone));
            }
            return builder.and(filters.toArray(Predicate[]::new));
        };
    }
}
