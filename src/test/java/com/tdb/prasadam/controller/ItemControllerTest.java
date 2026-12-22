package com.tdb.prasadam.controller;

import com.tdb.prasadam.support.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ItemControllerTest extends ApiTestBase {

    @Test
    void createsActiveItemByDefaultAndReturnsItsLocation() throws Exception {
        var response = postJson(itemsUrl(), """
                {"name": " Aravana ", "price": 100}""");

        response.andExpect(status().isCreated())
                .andExpect(header().string("Location", itemsUrl() + "/" + idOf(response)))
                .andExpect(jsonPath("$.name").value("Aravana"))
                .andExpect(jsonPath("$.price").value(100.00))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void updatesItemAndKeepsActiveFlagWhenLeftOut() throws Exception {
        long id = createItem("Appam", "50");
        putJson(itemsUrl() + "/" + id, """
                {"name": "Appam", "price": 55.50, "active": false}""").andExpect(status().isOk());

        putJson(itemsUrl() + "/" + id, """
                {"name": "Unniyappam", "price": 60}""").andExpect(status().isOk());

        getJson(itemsUrl() + "/" + id)
                .andExpect(jsonPath("$.name").value("Unniyappam"))
                .andExpect(jsonPath("$.price").value(60.00))
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void listsOnlyTheTemplesOwnItems() throws Exception {
        createItem("Aravana", "100");
        createItem("Appam", "50");
        templeId = createTemple();
        createItem("Payasam", "80");

        getJson(itemsUrl()).andExpect(status().isOk()).andExpect(jsonPath("$[*].name", contains("Payasam")));
    }

    @Test
    void rejectsDuplicateNameInSameTempleIgnoringCase() throws Exception {
        createItem("Aravana", "100");

        postJson(itemsUrl(), """
                {"name": "ARAVANA", "price": 90}""").andExpect(status().isConflict());
    }

    @ParameterizedTest
    @CsvSource({"'', 100, name", "Aravana, 0, price", "Aravana, -5, price", "Aravana, 10.005, price",
            "Aravana, 100000, price", "Aravana, null, price", "Aravana, '\"cheap\"', price"})
    void rejectsInvalidItemNamingTheField(String name, String price, String badField) throws Exception {
        postJson(itemsUrl(), """
                {"name": "%s", "price": %s}""".formatted(name, price))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", contains(badField)));
    }

    @Test
    void unknownTempleOrItemIsNotFound() throws Exception {
        getJson("/api/temples/999999/items").andExpect(status().isNotFound());
        getJson(itemsUrl() + "/999999").andExpect(status().isNotFound());
    }

    @Test
    void itemOfAnotherTempleIsNotFound() throws Exception {
        long id = createItem("Aravana", "100");
        templeId = createTemple();

        getJson(itemsUrl() + "/" + id).andExpect(status().isNotFound());
    }
}
