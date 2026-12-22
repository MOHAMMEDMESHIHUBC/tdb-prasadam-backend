package com.tdb.prasadam.repository;

import com.tdb.prasadam.entity.PrasadamOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<PrasadamOrder, Long>,
        JpaSpecificationExecutor<PrasadamOrder> {

    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE PrasadamOrder o SET o.status = com.tdb.prasadam.entity.OrderStatus.CANCELLED
            WHERE o.id = :orderId AND o.status = com.tdb.prasadam.entity.OrderStatus.PLACED""")
    int cancelIfPlaced(@Param("orderId") Long orderId);
}
