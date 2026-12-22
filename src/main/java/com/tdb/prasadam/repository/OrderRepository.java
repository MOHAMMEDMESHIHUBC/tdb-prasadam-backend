package com.tdb.prasadam.repository;

import com.tdb.prasadam.entity.PrasadamOrder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<PrasadamOrder, Long> {
}
