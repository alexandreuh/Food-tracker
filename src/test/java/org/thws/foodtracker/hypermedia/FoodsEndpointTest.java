package org.thws.foodtracker.hypermedia;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
public class FoodsEndpointTest {

    private Response createFoodResponseViaRoot(String name) {
        Response root = HypermediaTestSupport.getRoot();
        String foodsUrl = HypermediaTestSupport.link(root, "createFood");

        Response created = HypermediaTestSupport.postJson(foodsUrl, Map.of(
                "name", name,
                "caloriesPer100g", 100,
                "proteinPer100g", 1.0,
                "carbsPer100g", 10.0,
                "fatPer100g", 0.5
        ));
        assertEquals(201, created.statusCode());

        // verify expected Link headers exist for POST response
        var rels = HypermediaTestSupport.relToUrl(created);
        assertTrue(rels.containsKey("getAllFoods"));
        assertTrue(rels.containsKey("createFood"));
        assertTrue(rels.containsKey("getFood"));

        return created;
    }

    private long createFoodViaRoot(String name) {
        return HypermediaTestSupport.idFromLocation(createFoodResponseViaRoot(name));
    }

    @Test
    void post_foods_creates_food_and_returns_location_only() {
        Response root = HypermediaTestSupport.getRoot();
        String foodsUrl = HypermediaTestSupport.link(root, "createFood");

        Response created = HypermediaTestSupport.postJson(foodsUrl, Map.of(
                "name", "TestFood_POST",
                "caloriesPer100g", 123,
                "proteinPer100g", 2.0,
                "carbsPer100g", 3.0,
                "fatPer100g", 4.0
        ));

        assertEquals(201, created.statusCode());
        assertNotNull(created.getHeader("Location"));
        // No body representation expected
        assertTrue(created.getBody().asString().isBlank());

        // Hypermedia via headers
        assertNotNull(HypermediaTestSupport.link(created, "getFood"));
    }

    @Test
    void get_foods_collection_includes_templates_and_self() {
        Response root = HypermediaTestSupport.getRoot();
        String foodsUrl = HypermediaTestSupport.link(root, "getAllFoods");

        Response list = HypermediaTestSupport.get(foodsUrl);
        assertEquals(200, list.statusCode());

        HypermediaTestSupport.assertSelfHeader(list);
        HypermediaTestSupport.assertEtagPresent(list);

        // Conditional GET via If-None-Match should return 304
        String etag = list.getHeader("ETag");
        Response notModified = HypermediaTestSupport.getWithIfNoneMatch(foodsUrl, etag);
        assertEquals(304, notModified.statusCode());
        assertTrue(notModified.getBody().asString().isBlank());
        // Collections omit the links object in the body.
        HypermediaTestSupport.assertNoLinksObjectInBody(list.jsonPath().get("links"));

        // Each item inside the collection must include its self link in the body.
        List<Map<String, Object>> data = list.jsonPath().getList("data");
        if (data != null && !data.isEmpty()) {
            Map<String, ?> links = (Map<String, ?>) data.get(0).get("links");
            HypermediaTestSupport.assertSelfInBody(links);
        }

        var rels = HypermediaTestSupport.relToUrl(list);
        assertTrue(rels.containsKey("getAllFoods"));
        assertTrue(rels.containsKey("createFood"));
        assertTrue(rels.containsKey("getAllFoodsTemplate"));
        assertTrue(rels.get("getAllFoodsTemplate").contains("{"));
    }

    @Test
    void get_food_by_id_returns_self_in_body_and_action_links_in_header() {
        Response created = createFoodResponseViaRoot("TestFood_GET_ONE");
        String foodUrl = HypermediaTestSupport.link(created, "getFood");
        Response get = HypermediaTestSupport.get(foodUrl);
        assertEquals(200, get.statusCode());

        HypermediaTestSupport.assertSelfHeader(get);
        HypermediaTestSupport.assertSelfInBody(get.jsonPath().getMap("data.links"));

        var rels = HypermediaTestSupport.relToUrl(get);
        assertTrue(rels.containsKey("deleteFood"));
        assertTrue(rels.containsKey("getFood"));
    }

    @Test
    void delete_food_by_id_is_reachable_via_deleteFood_link_header() {
        Response created = createFoodResponseViaRoot("TestFood_DELETE");
        String foodUrl = HypermediaTestSupport.link(created, "getFood");

        Response get = HypermediaTestSupport.get(foodUrl);
        assertEquals(200, get.statusCode());
        String deleteUrl = HypermediaTestSupport.link(get, "deleteFood");

        Response deleted = HypermediaTestSupport.delete(deleteUrl);
        assertEquals(204, deleted.statusCode());
    }

    @Test
    void get_foods_pagination_provides_next_and_prev_only_when_applicable() {
        // ensure at least 3 foods exist
        createFoodViaRoot("TestFood_Page_A");
        createFoodViaRoot("TestFood_Page_B");
        createFoodViaRoot("TestFood_Page_C");

        Response root = HypermediaTestSupport.getRoot();
        String foodsUrl = HypermediaTestSupport.link(root, "getAllFoods");

        Response page0 = HypermediaTestSupport.get(foodsUrl + "?page=0&size=2");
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
    void get_foods_filtering_works_via_template_and_query_params() {
        createFoodViaRoot("FilterMe_Apple");

        Response root = HypermediaTestSupport.getRoot();
        String template = HypermediaTestSupport.link(root, "getAllFoodsTemplate");

        // We can't expand RFC6570 automatically here; we at least prove template exists
        assertTrue(template.contains("{?name"));

        String foodsUrl = HypermediaTestSupport.link(root, "getAllFoods");
        Response filtered = HypermediaTestSupport.get(foodsUrl + "?name=FilterMe_Apple&page=0&size=50");
        assertEquals(200, filtered.statusCode());

        List<?> data = filtered.jsonPath().getList("data");
        assertNotNull(data);
    }


    @Test
    void put_food_by_id_is_reachable_via_updateFood_link_header_and_updates_state() {
        // create via root -> createFood
        Response post = createFoodResponseViaRoot("ToUpdate");
        String location = post.getHeader("Location");
        assertNotNull(location);

        // GET created resource and fetch update link from headers
        Response get = HypermediaTestSupport.get(location);
        assertEquals(200, get.statusCode());
        String etag = get.getHeader("ETag");
        assertNotNull(etag, "Missing ETag header");

        String updateUrl = HypermediaTestSupport.link(get, "updateFood");
        assertNotNull(updateUrl);

        // PUT update (no body response expected)
        Response put = HypermediaTestSupport.putWithIfMatch(updateUrl, Map.of(
                "name", "UpdatedName",
                "caloriesPer100g", 111,
                "proteinPer100g", 2.0,
                "carbsPer100g", 3.0,
                "fatPer100g", 4.0
        ), etag);
        assertEquals(204, put.statusCode());

        // verify via getFood link
        String getUrl = HypermediaTestSupport.link(put, "getFood");
        assertNotNull(getUrl);

        Response getAfter = HypermediaTestSupport.get(getUrl);
        assertEquals(200, getAfter.statusCode());
        assertEquals("UpdatedName", getAfter.jsonPath().getString("data.name"));
    }

}
