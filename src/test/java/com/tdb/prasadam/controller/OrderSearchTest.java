package com.tdb.prasadam.controller;

import com.jayway.jsonpath.JsonPath;
import com.tdb.prasadam.support.ApiTestBase;
import com.tdb.prasadam.support.SqlRecorder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderSearchTest extends ApiTestBase {

    private static final String ANJALI = "9876543210";
    private static final String RAVI = "9123456780";

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private SqlRecorder sql;

    private long item;

    @BeforeEach
    void createOrderableItem() throws Exception {
        item = createItem("Aravana", "100");
    }

    @Test
    void phoneSearchReturnsOnlyThatDevoteesOrders() throws Exception {
        long first = placeOrder(ANJALI, TODAY, item, 1);
        placeOrder(RAVI, TODAY, item, 1);
        long second = placeOrder(ANJALI, TOMORROW, item, 2);

        assertThat(idsOf("?phone=" + ANJALI)).containsExactly(first, second);
        assertThat(idsOf("?phone=0" + ANJALI)).containsExactly(first, second);
        assertThat(idsOf("?phone=9000000000")).isEmpty();
    }

    @Test
    void phoneSearchAcceptsCountryCodeWhosePlusArrivedAsASpace() throws Exception {
        long order = placeOrder(ANJALI, TODAY, item, 1);

        mvc.perform(get(ordersUrl()).param("phone", " 91" + ANJALI))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(order));
    }

    @Test
    void phoneSearchDoesNotReturnAnotherTemplesOrders() throws Exception {
        placeOrder(ANJALI, TODAY, item, 1);
        templeId = createTemple();

        assertThat(idsOf("?phone=" + ANJALI)).isEmpty();
    }

    @Test
    void filtersByDateAndStatusTogetherOrAlone() throws Exception {
        long placedToday = placeOrder(ANJALI, TODAY, item, 1);
        long cancelledToday = placeOrder(RAVI, TODAY, item, 1);
        long placedTomorrow = placeOrder(RAVI, TOMORROW, item, 1);
        jdbc.update("UPDATE orders SET status = 'CANCELLED' WHERE id = ?", cancelledToday);

        assertThat(idsOf("")).containsExactly(placedToday, cancelledToday, placedTomorrow);
        assertThat(idsOf("?collectionDate=" + TODAY)).containsExactly(placedToday, cancelledToday);
        assertThat(idsOf("?status=PLACED")).containsExactly(placedToday, placedTomorrow);
        assertThat(idsOf("?status=CANCELLED&collectionDate=" + TODAY)).containsExactly(cancelledToday);
        assertThat(idsOf("?status=PLACED&phone=" + RAVI)).containsExactly(placedTomorrow);
    }

    @Test
    void pagesHaveNoRepeatsOrGapsEvenWhenOrdersArriveInBetween() throws Exception {
        List<Long> placed = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            placed.add(placeOrder(ANJALI, TODAY, item, 1));
        }

        List<Long> seen = new ArrayList<>(idsOf("?page=1&size=2"));
        placed.add(placeOrder(RAVI, TODAY, item, 1));
        seen.addAll(idsOf("?page=2&size=2"));
        seen.addAll(idsOf("?page=3&size=2"));

        assertThat(seen).containsExactlyElementsOf(placed);
    }

    @ParameterizedTest
    @CsvSource({"1, 2, true, false", "2, 2, true, true", "3, 1, false, true", "4, 0, false, true"})
    void reportsWhetherThereIsANextAndPreviousPage(int page, int rows, boolean next, boolean previous)
            throws Exception {
        for (int i = 0; i < 5; i++) {
            placeOrder(ANJALI, TODAY, item, 1);
        }

        getJson(ordersUrl() + "?size=2&page=" + page)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(rows))
                .andExpect(jsonPath("$.page").value(page))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.hasNext").value(next))
                .andExpect(jsonPath("$.hasPrevious").value(previous));
    }

    @Test
    void emptyTempleReturnsOneEmptyPageWithDefaults() throws Exception {
        getJson(ordersUrl())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.hasNext").value(false))
                .andExpect(jsonPath("$.hasPrevious").value(false));
    }

    @ParameterizedTest
    @CsvSource({"page=0, page", "page=abc, page", "page=1000001, page", "size=0, size", "size=101, size",
            "phone=12345, phone", "status=LOST, status", "collectionDate=22-12-2026, collectionDate"})
    void invalidSearchIsRejectedNamingTheField(String query, String badField) throws Exception {
        getJson(ordersUrl() + "?" + query)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.length()").value(1))
                .andExpect(jsonPath("$.fieldErrors[0].field").value(badField));
    }

    @Test
    void unknownTempleIsNotFound() throws Exception {
        getJson("/api/temples/999999/orders").andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "?phone=9000000042                        | 9000000042           | IDX_ORDERS_TEMPLE_PHONE",
            "?collectionDate=2027-01-05               | 2027-01-05           | IDX_ORDERS_TEMPLE_DATE",
            "?status=CANCELLED                        | CANCELLED            | IDX_ORDERS_TEMPLE_STATUS",
            "?collectionDate=2027-01-05&status=PLACED | 2027-01-05,PLACED    | IDX_ORDERS_TEMPLE_DATE_STATUS"})
    void commonSearchesUseTheirIndex(String query, String filterValues, String index) throws Exception {
        jdbc.update("""
                INSERT INTO orders (temple_id, devotee_name, phone, collection_counter, collection_date, status,
                                    total, created_at)
                SELECT ?, 'Devotee', CAST(9000000000 + x AS VARCHAR), 'Pamba', DATEADD(DAY, MOD(x, 30), DATE '2027-01-01'),
                       CASE WHEN MOD(x, 10) = 0 THEN 'CANCELLED' ELSE 'PLACED' END, 100, CURRENT_TIMESTAMP
                FROM SYSTEM_RANGE(1, 3000)""", templeId);
        List<Object> parameters = new ArrayList<>(List.of(templeId));
        parameters.addAll(List.of(filterValues.split(",")));
        sql.clear();
        idsOf(query);

        List<String> searches = sql.statements().stream().filter(s -> s.contains("from orders")).toList();

        assertThat(searches).isNotEmpty();
        for (String search : searches) {
            List<Object> all = new ArrayList<>(parameters);
            if (search.contains("fetch first")) {
                all.addAll(List.of(0, 20));
            }
            String plan = jdbc.queryForObject("EXPLAIN " + search, String.class, all.toArray());
            assertThat(plan).contains("PUBLIC." + index + ":").doesNotContain("tableScan");
            if (search.contains("order by")) {
                assertThat(plan).contains("/* index sorted */");
            }
        }
    }

    private List<Long> idsOf(String query) throws Exception {
        String json = getJson(ordersUrl() + query).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(json, "$.content[*].id");
        return ids.stream().map(Number::longValue).toList();
    }
}
