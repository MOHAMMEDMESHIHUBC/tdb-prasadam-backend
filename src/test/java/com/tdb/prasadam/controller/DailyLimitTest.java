package com.tdb.prasadam.controller;

import com.tdb.prasadam.support.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DailyLimitTest extends ApiTestBase {

    private static final String PHONE = "9876543210";

    @Test
    void withFourOfFiveOrderedAnOrderForTwoIsRejectedAndOneSucceeds() throws Exception {
        long aravana = createLimitedItem("Aravana", 5);
        order(TOMORROW, line(aravana, 4)).andExpect(status().isCreated());

        order(TOMORROW, line(aravana, 2))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Aravana has only 1 left for " + TOMORROW)));
        order(TOMORROW, line(aravana, 1)).andExpect(status().isCreated());
        order(TOMORROW, line(aravana, 1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Aravana has none left for " + TOMORROW)));
    }

    @Test
    void eachCollectionDateHasItsOwnLimit() throws Exception {
        long aravana = createLimitedItem("Aravana", 5);

        order(TODAY, line(aravana, 5)).andExpect(status().isCreated());
        order(TOMORROW, line(aravana, 5)).andExpect(status().isCreated());
        order(TODAY, line(aravana, 1)).andExpect(status().isConflict());
    }

    @Test
    void itemWithoutALimitIsNotRestricted() throws Exception {
        long appam = createItem("Appam", "50");

        order(TOMORROW, line(appam, 1000)).andExpect(status().isCreated());
        order(TOMORROW, line(appam, 1000)).andExpect(status().isCreated());
    }

    @Test
    void rejectedOrderReservesNoneOfItsItems() throws Exception {
        long aravana = createLimitedItem("Aravana", 5);
        long appam = createLimitedItem("Appam", 1);

        order(TOMORROW, line(aravana, 5), line(appam, 2)).andExpect(status().isConflict());

        order(TOMORROW, line(aravana, 5), line(appam, 1)).andExpect(status().isCreated());
    }

    @Test
    void limitAddedLaterCountsEarlierOrders() throws Exception {
        long aravana = createItem("Aravana", "100");
        order(TOMORROW, line(aravana, 4)).andExpect(status().isCreated());
        setLimit(aravana, 5);

        order(TOMORROW, line(aravana, 2)).andExpect(status().isConflict());
        order(TOMORROW, line(aravana, 1)).andExpect(status().isCreated());
    }

    @Test
    void limitLoweredBelowWhatIsOrderedOnlyBlocksNewOrders() throws Exception {
        long aravana = createLimitedItem("Aravana", 5);
        long existing = idOf(order(TOMORROW, line(aravana, 4)).andExpect(status().isCreated()));
        setLimit(aravana, 2);

        order(TOMORROW, line(aravana, 1)).andExpect(status().isConflict());
        getJson("/api/orders/" + existing).andExpect(jsonPath("$.status").value("PLACED"));
    }

    @Test
    void limitIsKeptWhenAnUpdateLeavesItOutAndRemovedOnlyExplicitly() throws Exception {
        long aravana = createLimitedItem("Aravana", 5);
        putJson(itemsUrl() + "/" + aravana, """
                {"name": "Aravana", "price": 120}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyLimit").value(5));

        mvc.perform(delete(itemsUrl() + "/" + aravana + "/daily-limit")).andExpect(status().isNoContent());

        getJson(itemsUrl() + "/" + aravana).andExpect(jsonPath("$.dailyLimit").isEmpty());
        order(TOMORROW, line(aravana, 6)).andExpect(status().isCreated());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "2.5", "\"many\""})
    void invalidLimitIsRejected(String limit) throws Exception {
        postJson(itemsUrl(), """
                {"name": "Aravana", "price": 100, "dailyLimit": %s}""".formatted(limit))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("dailyLimit"));
    }

    private ResultActions order(String date, String... lines) throws Exception {
        return postJson(ordersUrl(), orderJson(PHONE, date, lines));
    }

    private void setLimit(long itemId, int limit) throws Exception {
        putJson(itemsUrl() + "/" + itemId, """
                {"name": "Aravana", "price": 100, "dailyLimit": %d}""".formatted(limit)).andExpect(status().isOk());
    }
}
