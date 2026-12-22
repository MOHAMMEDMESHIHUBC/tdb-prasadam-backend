package com.tdb.prasadam.controller;

import com.tdb.prasadam.support.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderControllerTest extends ApiTestBase {

    private static final String PHONE = "9876543210";

    @Test
    void orderForTwoAravanaAndOneAppamTotals250() throws Exception {
        long aravana = createItem("Aravana", "100");
        long appam = createItem("Appam", "50");

        long id = idOf(postJson(ordersUrl(), orderJson(PHONE, TOMORROW, line(aravana, 2), line(appam, 1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(250.00)));

        getJson("/api/orders/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(250.00))
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.devoteeName").value("Anjali Nair"))
                .andExpect(jsonPath("$.phone").value(PHONE))
                .andExpect(jsonPath("$.collectionCounter").value("Pamba"))
                .andExpect(jsonPath("$.collectionDate").value(TOMORROW))
                .andExpect(jsonPath("$.createdAt").value(TODAY + "T04:30:00Z"))
                .andExpect(jsonPath("$.lines[0].itemName").value("Aravana"))
                .andExpect(jsonPath("$.lines[0].lineTotal").value(200.00))
                .andExpect(jsonPath("$.lines[1].lineTotal").value(50.00));
    }

    @Test
    void orderForInactiveItemIsRejected() throws Exception {
        long item = createItem("Aravana", "100");
        putJson(itemsUrl() + "/" + item, """
                {"name": "Aravana", "price": 100, "active": false}""").andExpect(status().isOk());

        postJson(ordersUrl(), orderJson(PHONE, TOMORROW, line(item, 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("not available")));
    }

    @Test
    void totalSentByTheClientIsIgnored() throws Exception {
        long item = createItem("Aravana", "100");
        String body = orderJson(PHONE, TOMORROW, line(item, 3)).replaceFirst("\\{", "{\"total\": 1, ");

        postJson(ordersUrl(), body).andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(300.00));
    }

    @Test
    void laterPriceChangeDoesNotAlterAnExistingOrder() throws Exception {
        long item = createItem("Aravana", "100");
        long order = idOf(postJson(ordersUrl(), orderJson(PHONE, TOMORROW, line(item, 1))));
        putJson(itemsUrl() + "/" + item, """
                {"name": "Aravana Special", "price": 120}""").andExpect(status().isOk());

        getJson("/api/orders/" + order)
                .andExpect(jsonPath("$.total").value(100.00))
                .andExpect(jsonPath("$.lines[0].itemName").value("Aravana"));
    }

    @Test
    void createdAtIsTheSameWhenPlacedAndWhenReadBack() throws Exception {
        long item = createItem("Aravana", "100");
        clock.setIst(TODAY + "T10:00:00.123456789");
        String expected = TODAY + "T04:30:00.123456Z";

        long order = idOf(postJson(ordersUrl(), orderJson(PHONE, TOMORROW, line(item, 1)))
                .andExpect(jsonPath("$.createdAt").value(expected)));

        getJson("/api/orders/" + order).andExpect(jsonPath("$.createdAt").value(expected));
    }

    @Test
    void paiseAreAddedExactly() throws Exception {
        long item = createItem("Appam", "0.10");

        postJson(ordersUrl(), orderJson(PHONE, TOMORROW, line(item, 3)))
                .andExpect(jsonPath("$.total").value(0.30));
    }

    @Test
    void collectionTodayIsAllowedButYesterdayIsNotEvenJustAfterMidnightIst() throws Exception {
        long item = createItem("Aravana", "100");
        clock.setIst(TOMORROW + "T00:15:00");

        postJson(ordersUrl(), orderJson(PHONE, TOMORROW, line(item, 1))).andExpect(status().isCreated());
        postJson(ordersUrl(), orderJson(PHONE, TODAY, line(item, 1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("past")));
    }

    @Test
    void sameItemTwiceIsRejected() throws Exception {
        long item = createItem("Aravana", "100");

        postJson(ordersUrl(), orderJson(PHONE, TOMORROW, line(item, 1), line(item, 2)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("more than once")));
    }

    @Test
    void itemOfAnotherTempleIsNotFound() throws Exception {
        long item = createItem("Aravana", "100");
        templeId = createTemple();

        postJson(ordersUrl(), orderJson(PHONE, TOMORROW, line(item, 1))).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"+919876543210", "+91 9876543210", "09876543210"})
    void phoneIsStoredAsTenDigits(String phone) throws Exception {
        long item = createItem("Aravana", "100");

        postJson(ordersUrl(), orderJson(phone, TOMORROW, line(item, 1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.phone").value(PHONE));
    }

    @ParameterizedTest
    @CsvSource({"12345, 2026-12-23, 1, phone", "1234567890, 2026-12-23, 1, phone",
            "9876543210, tomorrow, 1, collectionDate", "9876543210, 2026-12-23, 0, lines[0].quantity",
            "9876543210, 2026-12-23, -1, lines[0].quantity", "9876543210, 2026-12-23, 1001, lines[0].quantity",
            "9876543210, 2026-12-23, 1.5, lines[0].quantity", "9876543210, 2026-12-23, null, lines[0].quantity"})
    void invalidFieldIsRejectedByName(String phone, String date, String quantity, String badField) throws Exception {
        String body = orderJson(phone, date, "{\"itemId\": 1, \"quantity\": " + quantity + "}");

        postJson(ordersUrl(), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem(badField)));
    }

    @Test
    void orderWithoutLinesIsRejected() throws Exception {
        postJson(ordersUrl(), orderJson(PHONE, TOMORROW))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("lines"));
    }

    @Test
    void unknownOrderIsNotFound() throws Exception {
        getJson("/api/orders/999999").andExpect(status().isNotFound());
    }
}
