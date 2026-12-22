package com.tdb.prasadam.repository;

import com.tdb.prasadam.dto.ItemCollection;
import com.tdb.prasadam.entity.PrasadamOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface OrderRepository extends JpaRepository<PrasadamOrder, Long>,
        JpaSpecificationExecutor<PrasadamOrder> {

    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE PrasadamOrder o SET o.status = com.tdb.prasadam.entity.OrderStatus.CANCELLED
            WHERE o.id = :orderId AND o.status = com.tdb.prasadam.entity.OrderStatus.PLACED""")
    int cancelIfPlaced(@Param("orderId") Long orderId);

    @Query("""
            SELECT new com.tdb.prasadam.dto.ItemCollection(i.id, i.name, SUM(l.quantity), SUM(l.lineTotal))
            FROM OrderLine l
            JOIN l.order o
            JOIN Item i ON i.id = l.itemId
            WHERE o.templeId = :templeId
              AND o.status = com.tdb.prasadam.entity.OrderStatus.PLACED
              AND o.createdAt >= :from
              AND o.createdAt < :to
            GROUP BY i.id, i.name
            ORDER BY i.name, i.id""")
    List<ItemCollection> sumPlacedBetween(@Param("templeId") Long templeId, @Param("from") Instant from,
                                          @Param("to") Instant to);
}
