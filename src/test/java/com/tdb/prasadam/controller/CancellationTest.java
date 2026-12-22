package com.tdb.prasadam.controller;

import com.tdb.prasadam.support.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CancellationTest extends ApiTestBase {

    private static final String PHONE = "9876543210";

    @Test
    void cancelledOrderFreesTheDailyLimitOfEveryItem() throws Exception {
        long aravana = createLimitedItem("Aravana", 5);
        long appam = createLimitedItem("Appam", 2);
        long order = idOf(order(line(aravana, 5), line(appam, 2)).andExpect(status().isCreated()));
        order(line(aravana, 1)).andExpect(status().isConflict());

        cancel(order).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));

        getJson("/api/orders/" + order).andExpect(jsonPath("$.status").value("CANCELLED"));
        order(line(aravana, 5), line(appam, 2)).andExpect(status().isCreated());
        order(line(aravana, 1)).andExpect(status().isConflict());
    }

    @Test
    void cancellingTwiceFreesTheLimitOnlyOnce() throws Exception {
        long aravana = createLimitedItem("Aravana", 5);
        long cancelled = placeOrder(PHONE, TOMORROW, aravana, 2);
        placeOrder(PHONE, TOMORROW, aravana, 3);

        cancel(cancelled).andExpect(status().isOk());
        cancel(cancelled).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));

        order(line(aravana, 3)).andExpect(status().isConflict());
        order(line(aravana, 2)).andExpect(status().isCreated());
    }

    @Test
    void orderCanBeCancelledUntilTheEndOfItsCollectionDateInIst() throws Exception {
        long aravana = createLimitedItem("Aravana", 5);
        long first = placeOrder(PHONE, TODAY, aravana, 1);
        long second = placeOrder(PHONE, TODAY, aravana, 1);

        clock.setIst(TODAY + "T23:59:59");
        cancel(first).andExpect(status().isOk());

        clock.setIst(TOMORROW + "T00:00:00");
        cancel(second)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("collection date")));
        cancel(first).andExpect(status().isOk());
        getJson("/api/orders/" + second).andExpect(jsonPath("$.status").value("PLACED"));
    }

    @Test
    void unknownOrderIsNotFound() throws Exception {
        cancel(999999).andExpect(status().isNotFound());
    }

    private ResultActions cancel(long orderId) throws Exception {
        return postJson("/api/orders/" + orderId + "/cancel", "");
    }

    private ResultActions order(String... lines) throws Exception {
        return postJson(ordersUrl(), orderJson(PHONE, TOMORROW, lines));
    }
}
