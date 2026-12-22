package com.tdb.prasadam.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;

@Repository
public class DailyUsageRepository {

    private final JdbcClient jdbc;

    public DailyUsageRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public boolean reserve(Long itemId, LocalDate collectionDate, int quantity) {
        jdbc.sql("""
                        INSERT INTO item_daily_usage (item_id, collection_date, reserved)
                        VALUES (:itemId, :collectionDate, 0)
                        ON CONFLICT DO NOTHING""")
                .param("itemId", itemId)
                .param("collectionDate", collectionDate)
                .update();
        int updated = jdbc.sql("""
                        UPDATE item_daily_usage
                        SET reserved = reserved + :quantity
                        WHERE item_id = :itemId
                          AND collection_date = :collectionDate
                          AND NOT EXISTS (SELECT 1 FROM items
                                          WHERE id = :itemId AND reserved + :quantity > daily_limit)""")
                .param("itemId", itemId)
                .param("collectionDate", collectionDate)
                .param("quantity", quantity)
                .update();
        return updated == 1;
    }

    public void release(Long itemId, LocalDate collectionDate, int quantity) {
        jdbc.sql("""
                        UPDATE item_daily_usage
                        SET reserved = reserved - :quantity
                        WHERE item_id = :itemId AND collection_date = :collectionDate""")
                .param("itemId", itemId)
                .param("collectionDate", collectionDate)
                .param("quantity", quantity)
                .update();
    }

    public long remaining(Long itemId, LocalDate collectionDate) {
        return jdbc.sql("""
                        SELECT COALESCE(GREATEST(i.daily_limit - u.reserved, 0), 0)
                        FROM items i
                        JOIN item_daily_usage u ON u.item_id = i.id
                        WHERE i.id = :itemId AND u.collection_date = :collectionDate""")
                .param("itemId", itemId)
                .param("collectionDate", collectionDate)
                .query(Long.class)
                .single();
    }
}
