package com.tdb.prasadam.controller;

import com.tdb.prasadam.support.ApiTestBase;
import com.tdb.prasadam.support.SqlRecorder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DailyCollectionReportTest extends ApiTestBase {

    private static final String PHONE = "9876543210";
    private static final String YESTERDAY = "2026-12-21";

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private SqlRecorder sql;

    @Test
    void totalEqualsTheSumOfTheItemsToThePaisa() throws Exception {
        long aravana = createItem("Aravana", "100.10");
        long appam = createItem("Appam", "33.33");
        order(line(aravana, 2), line(appam, 3));
        order(line(appam, 1));
        putJson(itemsUrl() + "/" + appam, """
                {"name": "Appam", "price": 40.05}""").andExpect(status().isOk());
        order(line(appam, 2));

        report(TODAY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.templeId").value(templeId))
                .andExpect(jsonPath("$.date").value(TODAY))
                .andExpect(jsonPath("$.items[*].itemName", contains("Appam", "Aravana")))
                .andExpect(jsonPath("$.items[*].quantity", contains(6, 2)))
                .andExpect(jsonPath("$.items[*].amount", contains(213.42, 200.20)))
                .andExpect(jsonPath("$.totalAmount").value(413.62));
    }

    @Test
    void cancelledOrderIsNotCounted() throws Exception {
        long aravana = createItem("Aravana", "100");
        long cancelled = placeOrder(PHONE, TOMORROW, aravana, 4);
        placeOrder(PHONE, TOMORROW, aravana, 1);
        postJson("/api/orders/" + cancelled + "/cancel", "").andExpect(status().isOk());

        report(TODAY)
                .andExpect(jsonPath("$.items[0].quantity").value(1))
                .andExpect(jsonPath("$.totalAmount").value(100.00));
    }

    @Test
    void orderPlacedAtQuarterPastMidnightIstCountsOnThatDate() throws Exception {
        long aravana = createItem("Aravana", "100");
        clock.setIst(YESTERDAY + "T23:59:59");
        placeOrder(PHONE, TOMORROW, aravana, 1);
        clock.setIst(TODAY + "T00:00:00");
        placeOrder(PHONE, TOMORROW, aravana, 2);
        clock.setIst(TODAY + "T00:15:00");
        placeOrder(PHONE, TOMORROW, aravana, 4);

        report(YESTERDAY).andExpect(jsonPath("$.items[0].quantity").value(1));
        report(TODAY).andExpect(jsonPath("$.items[0].quantity").value(6));
        report(TOMORROW).andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    void anotherTemplesOrdersAreNotCountedAndAnEmptyDayTotalsZero() throws Exception {
        placeOrder(PHONE, TOMORROW, createItem("Aravana", "100"), 1);
        templeId = createTemple();

        report(TODAY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.totalAmount").value(0.00));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?date=22-12-2026", "?date=2026-02-30"})
    void missingOrInvalidDateIsRejected(String query) throws Exception {
        getJson("/api/temples/" + templeId + "/reports/daily-collection" + query)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("date")));
    }

    @Test
    void unknownTempleIsNotFound() throws Exception {
        getJson("/api/temples/999999/reports/daily-collection?date=" + TODAY).andExpect(status().isNotFound());
    }

    @Test
    void reportReadsOnlyThatDaysOrdersFromItsIndex() throws Exception {
        jdbc.update("""
                INSERT INTO orders (temple_id, devotee_name, phone, collection_counter, collection_date, status,
                                    total, created_at)
                SELECT ?, 'Devotee', '9876543210', 'Pamba', DATE '2027-01-01', 'PLACED', 100,
                       DATEADD(HOUR, -x, TIMESTAMP WITH TIME ZONE '2026-12-22 10:00:00+05:30')
                FROM SYSTEM_RANGE(1, 3000)""", templeId);
        sql.clear();
        report(TODAY).andExpect(status().isOk());

        String search = sql.statements().stream().filter(s -> s.contains("order_lines")).findFirst().orElseThrow();
        String plan = jdbc.queryForObject("EXPLAIN " + search, String.class, templeId,
                "2026-12-22 00:00:00+05:30", "2026-12-23 00:00:00+05:30");

        assertThat(plan).contains("PUBLIC.IDX_ORDERS_TEMPLE_CREATED_AT:").doesNotContain("tableScan");
    }

    private void order(String... lines) throws Exception {
        postJson(ordersUrl(), orderJson(PHONE, TOMORROW, lines)).andExpect(status().isCreated());
    }

    private ResultActions report(String date) throws Exception {
        return getJson("/api/temples/" + templeId + "/reports/daily-collection?date=" + date);
    }
}
