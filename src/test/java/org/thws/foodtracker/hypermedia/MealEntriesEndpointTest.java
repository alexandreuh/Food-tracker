package org.thws.foodtracker.hypermedia;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
public class MealEntriesEndpointTest {

    private Response createMealResponseViaRoot(String date, String type) {
        Response root = HypermediaTestSupport.getRoot();
        String mealsUrl = HypermediaTestSupport.link(root, "createMeal");

        Response created = HypermediaTestSupport.postJson(mealsUrl, Map.of(
                "date", date,
                "mealType", type
        ));
        assertEquals(201, created.statusCode());
        assertNotNull(created.getHeader("Location"));
        assertTrue(created.getBody().asString().isBlank());
        assertNotNull(HypermediaTestSupport.link(created, "getMeal"));
        return created;
    }

    private long createFood() {
        Response root = HypermediaTestSupport.getRoot();
        String foodsUrl = HypermediaTestSupport.link(root, "createFood");
        Response created = HypermediaTestSupport.postJson(foodsUrl, Map.of(
                "name", "EntryFood_" + System.nanoTime(),
                "caloriesPer100g", 100,
                "proteinPer100g", 1.0,
                "carbsPer100g", 10.0,
                "fatPer100g", 0.5
        ));
        assertEquals(201, created.statusCode());
        return HypermediaTestSupport.idFromLocation(created);
    }

    private String createMealAndGetMealUrl() {
        Response root = HypermediaTestSupport.getRoot();
        String mealsUrl = HypermediaTestSupport.link(root, "createMeal");
        Response created = HypermediaTestSupport.postJson(mealsUrl, Map.of(
                "date", "2025-12-28",
                "mealType", "LUNCH"
        ));
        assertEquals(201, created.statusCode());
        return HypermediaTestSupport.link(created, "getMeal");
    }

    private String entriesCollectionUrlFromMeal(String mealUrl) {
        Response meal = HypermediaTestSupport.get(mealUrl);
        assertEquals(200, meal.statusCode());
        return HypermediaTestSupport.link(meal, "getAllEntries");
    }

    @Test
    void post_entries_creates_entry_and_returns_location_only() {
        long foodId = createFood();
        String mealUrl = createMealAndGetMealUrl();
        String entriesUrl = entriesCollectionUrlFromMeal(mealUrl);

        Response created = HypermediaTestSupport.postJson(entriesUrl, Map.of(
                "foodId", foodId,
                "amountGrams", 150
        ));
        assertEquals(201, created.statusCode());
        assertNotNull(created.getHeader("Location"));
        assertTrue(created.getBody().asString().isBlank());
        assertNotNull(HypermediaTestSupport.link(created, "getEntry"));
    }

    @Test
    void get_entries_collection_includes_template_and_self() {
        String mealUrl = createMealAndGetMealUrl();
        String entriesUrl = entriesCollectionUrlFromMeal(mealUrl);

        Response list = HypermediaTestSupport.get(entriesUrl);
        assertEquals(200, list.statusCode());
        HypermediaTestSupport.assertSelfHeader(list);
        HypermediaTestSupport.assertEtagPresent(list);
        String etag = list.getHeader("ETag");
        Response notModified = HypermediaTestSupport.getWithIfNoneMatch(entriesUrl, etag);
        assertEquals(304, notModified.statusCode());
        assertTrue(notModified.getBody().asString().isBlank());
        HypermediaTestSupport.assertNoLinksObjectInBody(list.jsonPath().get("links"));

        // Each item inside the collection must include its self link in the body.
        java.util.List<java.util.Map<String, Object>> data = list.jsonPath().getList("data");
        if (data != null && !data.isEmpty()) {
            java.util.Map<String, ?> links = (java.util.Map<String, ?>) data.get(0).get("links");
            HypermediaTestSupport.assertSelfInBody(links);
        }

        var rels = HypermediaTestSupport.relToUrl(list);
        assertTrue(rels.containsKey("getAllEntries"));
        assertTrue(rels.containsKey("createEntry"));
        assertTrue(rels.containsKey("getAllEntriesTemplate"));
        assertTrue(rels.get("getAllEntriesTemplate").contains("{"));
    }

    @Test
    void get_entry_by_id_returns_self_in_body_and_delete_link_in_header() {
        long foodId = createFood();
        String mealUrl = createMealAndGetMealUrl();
        String entriesUrl = entriesCollectionUrlFromMeal(mealUrl);

        Response created = HypermediaTestSupport.postJson(entriesUrl, Map.of(
                "foodId", foodId,
                "amountGrams", 120
        ));
        assertEquals(201, created.statusCode());
        String entryUrl = HypermediaTestSupport.link(created, "getEntry");

        Response get = HypermediaTestSupport.get(entryUrl);
        assertEquals(200, get.statusCode());
        HypermediaTestSupport.assertSelfHeader(get);
        HypermediaTestSupport.assertSelfInBody(get.jsonPath().getMap("data.links"));
        assertNotNull(HypermediaTestSupport.link(get, "deleteEntry"));
    }

    @Test
    void delete_entry_is_reachable_via_deleteEntry_link() {
        long foodId = createFood();
        String mealUrl = createMealAndGetMealUrl();
        String entriesUrl = entriesCollectionUrlFromMeal(mealUrl);

        Response created = HypermediaTestSupport.postJson(entriesUrl, Map.of(
                "foodId", foodId,
                "amountGrams", 90
        ));
        assertEquals(201, created.statusCode());
        String entryUrl = HypermediaTestSupport.link(created, "getEntry");

        Response get = HypermediaTestSupport.get(entryUrl);
        assertEquals(200, get.statusCode());
        String deleteUrl = HypermediaTestSupport.link(get, "deleteEntry");

        Response deleted = HypermediaTestSupport.delete(deleteUrl);
        assertEquals(204, deleted.statusCode());
    }

    @Test
    void get_entries_pagination_provides_next_and_prev_when_applicable() {
        long foodId = createFood();
        String mealUrl = createMealAndGetMealUrl();
        String entriesUrl = entriesCollectionUrlFromMeal(mealUrl);

        // create 3 entries
        for (int i = 0; i < 3; i++) {
            Response created = HypermediaTestSupport.postJson(entriesUrl, Map.of(
                    "foodId", foodId,
                    "amountGrams", 50 + i
            ));
            assertEquals(201, created.statusCode());
        }

        Response page0 = HypermediaTestSupport.get(entriesUrl + "?page=0&size=2");
        assertEquals(200, page0.statusCode());
        var rels0 = HypermediaTestSupport.relToUrl(page0);
        assertFalse(rels0.containsKey("prev"));
        assertTrue(rels0.containsKey("next"));

        Response page1 = HypermediaTestSupport.get(rels0.get("next"));
        assertEquals(200, page1.statusCode());
        var rels1 = HypermediaTestSupport.relToUrl(page1);
        assertTrue(rels1.containsKey("prev"));
    }


    @Test
    void put_entry_by_id_is_reachable_via_updateEntry_link_header_and_updates_state() {
        // create dependencies via hypermedia
        long foodId = createFood();
        Response mealPost = createMealResponseViaRoot("2025-12-30", "LUNCH");
        String mealLocation = mealPost.getHeader("Location");
        assertNotNull(mealLocation);

        Response mealGet = HypermediaTestSupport.get(mealLocation);
        assertEquals(200, mealGet.statusCode());

        String entriesUrl = HypermediaTestSupport.link(mealGet, "getAllEntries");
        assertNotNull(entriesUrl);

        Response entryPost = HypermediaTestSupport.post(entriesUrl, Map.of(
                "foodId", foodId,
                "amountGrams", 100
        ));
        assertEquals(201, entryPost.statusCode());
        String entryLocation = entryPost.getHeader("Location");
        assertNotNull(entryLocation);

        Response entryGet = HypermediaTestSupport.get(entryLocation);
        assertEquals(200, entryGet.statusCode());
        String etag = entryGet.getHeader("ETag");
        assertNotNull(etag, "Missing ETag header");

        String updateUrl = HypermediaTestSupport.link(entryGet, "updateEntry");
        assertNotNull(updateUrl);

        Response put = HypermediaTestSupport.putWithIfMatch(updateUrl, Map.of(
                "amountGrams", 250
        ), etag);
        assertEquals(204, put.statusCode());

        String getUrl = HypermediaTestSupport.link(put, "getEntry");
        assertNotNull(getUrl);

        Response after = HypermediaTestSupport.get(getUrl);
        assertEquals(200, after.statusCode());
        assertEquals(250.0f, after.jsonPath().getFloat("data.amountGrams"), 0.001f);
    }

}
