package com.tdb.prasadam.support;

import com.jayway.jsonpath.JsonPath;
import com.tdb.prasadam.entity.Temple;
import com.tdb.prasadam.repository.TempleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import({ApiTestBase.FixedTime.class, SqlRecorder.class})
public abstract class ApiTestBase {

    protected static final String TODAY = "2026-12-22";
    protected static final String TOMORROW = "2026-12-23";

    static class FixedTime {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(TODAY + "T10:00:00");
        }
    }

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected MutableClock clock;
    @Autowired
    private TempleRepository temples;

    protected long templeId;

    @BeforeEach
    void startOnTodayWithOwnTemple() {
        clock.setIst(TODAY + "T10:00:00");
        templeId = createTemple();
    }

    protected long createTemple() {
        return temples.save(new Temple("Temple " + UUID.randomUUID())).getId();
    }

    protected ResultActions getJson(String url) throws Exception {
        return mvc.perform(get(url));
    }

    protected ResultActions postJson(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected ResultActions putJson(String url, String body) throws Exception {
        return mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected String itemsUrl() {
        return "/api/temples/" + templeId + "/items";
    }

    protected String ordersUrl() {
        return "/api/temples/" + templeId + "/orders";
    }

    protected long createItem(String name, String price) throws Exception {
        return idOf(postJson(itemsUrl(), """
                {"name": "%s", "price": %s}""".formatted(name, price)).andExpect(status().isCreated()));
    }

    protected long createLimitedItem(String name, int dailyLimit) throws Exception {
        return idOf(postJson(itemsUrl(), """
                {"name": "%s", "price": 100, "dailyLimit": %d}""".formatted(name, dailyLimit))
                .andExpect(status().isCreated()));
    }

    protected long placeOrder(String phone, String collectionDate, long itemId, int quantity) throws Exception {
        return idOf(postJson(ordersUrl(), orderJson(phone, collectionDate, line(itemId, quantity)))
                .andExpect(status().isCreated()));
    }

    public static String line(long itemId, int quantity) {
        return """
                {"itemId": %d, "quantity": %d}""".formatted(itemId, quantity);
    }

    public static String orderJson(String phone, String collectionDate, String... lines) {
        return """
                {"devoteeName": "Anjali Nair", "phone": "%s", "collectionCounter": "Pamba",
                 "collectionDate": "%s", "lines": [%s]}""".formatted(phone, collectionDate, String.join(",", lines));
    }

    protected static long idOf(ResultActions response) throws Exception {
        Number id = JsonPath.read(response.andReturn().getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }
}
