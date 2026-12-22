package com.tdb.prasadam.controller;

import com.tdb.prasadam.support.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = "spring.datasource.hikari.connection-init-sql=SET LOCK_TIMEOUT 100")
class LockTimeoutTest extends ApiTestBase {

    private static final String PHONE = "9876543210";

    @Autowired
    private DataSource dataSource;

    @Test
    void orderThatWaitsTooLongForTheLimitIsAskedToRetryAndReservesNothing() throws Exception {
        long aravana = createLimitedItem("Aravana", 2);
        placeOrder(PHONE, TOMORROW, aravana, 1);

        try (Connection other = dataSource.getConnection(); Statement statement = other.createStatement()) {
            other.setAutoCommit(false);
            statement.executeUpdate("UPDATE item_daily_usage SET reserved = reserved WHERE item_id = " + aravana);

            postJson(ordersUrl(), orderJson(PHONE, TOMORROW, line(aravana, 1)))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.message", containsString("try again")));
            other.rollback();
        }

        placeOrder(PHONE, TOMORROW, aravana, 1);
    }
}
