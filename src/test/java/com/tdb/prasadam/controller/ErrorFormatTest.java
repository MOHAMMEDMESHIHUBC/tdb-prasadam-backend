package com.tdb.prasadam.controller;

import com.tdb.prasadam.support.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Errors raised by our code and by Spring itself must all have the same JSON shape. */
class ErrorFormatTest extends ApiTestBase {

    @Test
    void everyKindOfErrorHasTheSameShape() throws Exception {
        expectError(getJson("/api/orders/999999"), 404, "Not Found", "/api/orders/999999");
        expectError(getJson("/api/orders/abc"), 400, "Bad Request", "/api/orders/abc");
        expectError(getJson("/api/nothing-here"), 404, "Not Found", "/api/nothing-here");
        expectError(postJson(itemsUrl(), "{not json"), 400, "Bad Request", itemsUrl());
        expectError(postJson(itemsUrl(), "{}"), 400, "Bad Request", itemsUrl());
        expectError(mvc.perform(delete(itemsUrl())), 405, "Method Not Allowed", itemsUrl());
    }

    private static void expectError(ResultActions response, int code, String error, String path) throws Exception {
        response.andExpect(status().is(code))
                .andExpect(jsonPath("$.timestamp").value(TODAY + "T04:30:00Z"))
                .andExpect(jsonPath("$.status").value(code))
                .andExpect(jsonPath("$.error").value(error))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value(path))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }
}
