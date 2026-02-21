package org.thws.foodtracker.hypermedia;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
public class MealsEndpointTest {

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

    @Test
    void post_meals_creates_meal_and_returns_location_only() {
        createMealResponseViaRoot("2025-12-28", "LUNCH");
    }

    @Test
    void get_meals_collection_includes_template_and_self() {
        Response root = HypermediaTestSupport.getRoot();
        String mealsUrl = HypermediaTestSupport.link(root, "getAllMeals");

        Response list = HypermediaTestSupport.get(mealsUrl);
        assertEquals(200, list.statusCode());

        HypermediaTestSupport.assertSelfHeader(list);
        HypermediaTestSupport.assertEtagPresent(list);
        String etag = list.getHeader("ETag");
        Response notModified = HypermediaTestSupport.getWithIfNoneMatch(mealsUrl, etag);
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
        assertTrue(rels.containsKey("getAllMeals"));
        assertTrue(rels.containsKey("createMeal"));
        assertTrue(rels.containsKey("getAllMealsTemplate"));
        assertTrue(rels.get("getAllMealsTemplate").contains("{"));
    }

    @Test
    void get_meal_by_id_returns_self_in_body_and_entry_links_in_header() {
        Response created = createMealResponseViaRoot("2025-12-28", "DINNER");
        String mealUrl = HypermediaTestSupport.link(created, "getMeal");

        Response get = HypermediaTestSupport.get(mealUrl);
        assertEquals(200, get.statusCode());

        HypermediaTestSupport.assertSelfHeader(get);
        HypermediaTestSupport.assertSelfInBody(get.jsonPath().getMap("data.links"));

        var rels = HypermediaTestSupport.relToUrl(get);
        assertTrue(rels.containsKey("deleteMeal"));
        assertTrue(rels.containsKey("getAllEntries"));
        assertTrue(rels.containsKey("createEntry"));
    }

    @Test
    void delete_meal_by_id_is_reachable_via_deleteMeal_link() {
        Response created = createMealResponseViaRoot("2025-12-28", "BREAKFAST");
        String mealUrl = HypermediaTestSupport.link(created, "getMeal");

        Response get = HypermediaTestSupport.get(mealUrl);
        assertEquals(200, get.statusCode());
        String deleteUrl = HypermediaTestSupport.link(get, "deleteMeal");

        Response deleted = HypermediaTestSupport.delete(deleteUrl);
        assertEquals(204, deleted.statusCode());
    }

    @Test
    void get_meals_pagination_provides_next_and_prev_only_when_applicable() {
        // ensure enough meals exist
        createMealResponseViaRoot("2025-12-29", "LUNCH");
        createMealResponseViaRoot("2025-12-29", "DINNER");
        createMealResponseViaRoot("2025-12-29", "SNACK");

        Response root = HypermediaTestSupport.getRoot();
        String mealsUrl = HypermediaTestSupport.link(root, "getAllMeals");

        Response page0 = HypermediaTestSupport.get(mealsUrl + "?page=0&size=2");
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
    void get_meals_filtering_by_date_works_and_template_exists() {
        createMealResponseViaRoot("2025-12-27", "LUNCH");

        Response root = HypermediaTestSupport.getRoot();
        String template = HypermediaTestSupport.link(root, "getAllMealsTemplate");
        assertTrue(template.contains("{?date"));
        assertTrue(template.contains("mealType"));

        String mealsUrl = HypermediaTestSupport.link(root, "getAllMeals");
        Response filtered = HypermediaTestSupport.get(mealsUrl + "?date=2025-12-27&page=0&size=50");
        assertEquals(200, filtered.statusCode());
    }

    @Test
    void get_meals_filtering_by_mealType_works() {
        createMealResponseViaRoot("2025-12-27", "BREAKFAST");
        createMealResponseViaRoot("2025-12-27", "DINNER");

        Response root = HypermediaTestSupport.getRoot();
        String mealsUrl = HypermediaTestSupport.link(root, "getAllMeals");

        Response filtered = HypermediaTestSupport.get(mealsUrl + "?mealType=BREAKFAST&page=0&size=50");
        assertEquals(200, filtered.statusCode());

        java.util.List<java.util.Map<String, Object>> data = filtered.jsonPath().getList("data");
        if (data != null) {
            for (var item : data) {
                assertEquals("BREAKFAST", item.get("type"));
            }
        }
    }


    @Test
    void put_meal_by_id_is_reachable_via_updateMeal_link_header_and_updates_state() {
        // create meal via root -> createMeal
        Response post = createMealResponseViaRoot("2025-12-28", "LUNCH");
        String location = post.getHeader("Location");
        assertNotNull(location);

        Response get = HypermediaTestSupport.get(location);
        assertEquals(200, get.statusCode());
        String etag = get.getHeader("ETag");
        assertNotNull(etag, "Missing ETag header");

        String updateUrl = HypermediaTestSupport.link(get, "updateMeal");
        assertNotNull(updateUrl);

        Response put = HypermediaTestSupport.putWithIfMatch(updateUrl, Map.of(
                "date", "2025-12-29",
                "mealType", "DINNER"
        ), etag);
        assertEquals(204, put.statusCode());

        String getUrl = HypermediaTestSupport.link(put, "getMeal");
        assertNotNull(getUrl);

        Response getAfter = HypermediaTestSupport.get(getUrl);
        assertEquals(200, getAfter.statusCode());
        assertEquals("2025-12-29", getAfter.jsonPath().getString("data.date"));
        assertEquals("DINNER", getAfter.jsonPath().getString("data.type"));
    }

}
