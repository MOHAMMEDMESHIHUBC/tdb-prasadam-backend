package com.tdb.prasadam.controller;

import com.tdb.prasadam.PrasadamApplication;
import com.tdb.prasadam.entity.Item;
import com.tdb.prasadam.entity.Temple;
import com.tdb.prasadam.repository.ItemRepository;
import com.tdb.prasadam.repository.TempleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;

import static com.tdb.prasadam.support.ApiTestBase.line;
import static com.tdb.prasadam.support.ApiTestBase.orderJson;
import static com.tdb.prasadam.support.MutableClock.IST;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class DailyLimitConcurrencyTest {

    private static final int REQUESTS = 20;
    private static final int OK = 200;
    private static final int CREATED = 201;
    private static final int CONFLICT = 409;

    @LocalServerPort
    private int port;
    @Autowired
    private TestRestTemplate http;
    @Autowired
    private TempleRepository temples;
    @Autowired
    private ItemRepository items;
    @Autowired
    private JdbcTemplate jdbc;

    private final String date = LocalDate.now(IST).plusDays(7).toString();
    private long templeId;

    @BeforeEach
    void createTemple() {
        templeId = temples.save(new Temple("Temple " + UUID.randomUUID())).getId();
    }

    @Test
    void exactlyFiveOfTwentySimultaneousOrdersSucceed() throws Exception {
        long aravana = createItem("Aravana", 5);

        List<Integer> statuses = placeTogether(List.of(port), i -> new String[]{line(aravana, 1)});

        assertFilledExactly(statuses, aravana, 5);
    }

    @Test
    void limitHoldsAcrossTwoRunningInstances() throws Exception {
        long aravana = createItem("Aravana", 5);
        try (var second = new SpringApplicationBuilder(PrasadamApplication.class).run("--server.port=0")) {
            int secondPort = second.getEnvironment().getRequiredProperty("local.server.port", Integer.class);

            List<Integer> statuses = placeTogether(List.of(port, secondPort), i -> new String[]{line(aravana, 1)});

            assertFilledExactly(statuses, aravana, 5);
        }
    }

    @Test
    void ordersListingItemsInOppositeOrderDoNotDeadlock() throws Exception {
        long aravana = createItem("Aravana", 10);
        long appam = createItem("Appam", 10);

        List<Integer> statuses = placeTogether(List.of(port), i -> i % 2 == 0
                ? new String[]{line(aravana, 1), line(appam, 1)}
                : new String[]{line(appam, 1), line(aravana, 1)});

        assertFilledExactly(statuses, aravana, 10);
        assertFilledExactly(statuses, appam, 10);
    }

    @Test
    void simultaneousCancellationsFreeTheLimitOnlyOnce() throws Exception {
        long aravana = createItem("Aravana", 5);
        String orders = "/api/temples/" + templeId + "/orders";
        String location = http.postForLocation(orders, jsonRequest(orderJson("9876543210", date, line(aravana, 2))))
                .toString();
        http.postForLocation(orders, jsonRequest(orderJson("9876543210", date, line(aravana, 3))));

        List<Integer> statuses = fireTogether(i -> "http://localhost:" + port + location + "/cancel",
                i -> jsonRequest(""));

        assertThat(statuses).containsOnly(OK).hasSize(REQUESTS);
        assertThat(reserved(aravana)).isEqualTo(3);
    }

    private long createItem(String name, int dailyLimit) {
        return items.save(new Item(templeId, name, new BigDecimal("100"), true, dailyLimit)).getId();
    }

    private void assertFilledExactly(List<Integer> statuses, long itemId, int limit) {
        assertThat(Collections.frequency(statuses, CREATED)).isEqualTo(limit);
        assertThat(Collections.frequency(statuses, CONFLICT)).isEqualTo(REQUESTS - limit);
        assertThat(jdbc.queryForObject("SELECT SUM(quantity) FROM order_lines WHERE item_id = ?", Integer.class, itemId))
                .isEqualTo(limit);
        assertThat(reserved(itemId)).isEqualTo(limit);
    }

    private Integer reserved(long itemId) {
        return jdbc.queryForObject("SELECT reserved FROM item_daily_usage WHERE item_id = ?", Integer.class, itemId);
    }

    private static HttpEntity<String> jsonRequest(String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }

    private List<Integer> placeTogether(List<Integer> ports, IntFunction<String[]> linesOf) throws Exception {
        return fireTogether(
                i -> "http://localhost:" + ports.get(i % ports.size()) + "/api/temples/" + templeId + "/orders",
                i -> jsonRequest(orderJson("9876543210", date, linesOf.apply(i))));
    }

    private List<Integer> fireTogether(IntFunction<String> urlOf, IntFunction<HttpEntity<String>> requestOf)
            throws Exception {
        CountDownLatch ready = new CountDownLatch(REQUESTS);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(REQUESTS);
        try {
            List<Future<Integer>> responses = new ArrayList<>();
            for (int i = 0; i < REQUESTS; i++) {
                String url = urlOf.apply(i);
                HttpEntity<String> request = requestOf.apply(i);
                responses.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return http.postForEntity(url, request, String.class).getStatusCode().value();
                }));
            }
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> response : responses) {
                statuses.add(response.get(30, TimeUnit.SECONDS));
            }
            return statuses;
        } finally {
            pool.shutdownNow();
        }
    }
}
