package org.thws.foodtracker.hypermedia;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
public class GoalsEndpointTest {

    private static final String DATE = "2025-12-28";

    @Test
    void get_goals_collection_includes_template_and_self() {
        Response root = HypermediaTestSupport.getRoot();
        String goalsUrl = HypermediaTestSupport.link(root, "getAllGoals");

        Response list = HypermediaTestSupport.get(goalsUrl);
        assertEquals(200, list.statusCode());
        HypermediaTestSupport.assertSelfHeader(list);
        HypermediaTestSupport.assertEtagPresent(list);
        String etag = list.getHeader("ETag");
        Response notModified = HypermediaTestSupport.getWithIfNoneMatch(goalsUrl, etag);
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
        assertTrue(rels.containsKey("getAllGoals"));
        assertTrue(rels.containsKey("createGoal"));
        assertTrue(rels.containsKey("getAllGoalsTemplate"));
        assertTrue(rels.get("getAllGoalsTemplate").contains("{"));
    }

    @Test
    void put_goal_creates_or_updates_goal_and_returns_links() {
        Response root = HypermediaTestSupport.getRoot();
        String goalsUrl = HypermediaTestSupport.link(root, "getAllGoals");

        String goalUrl = goalsUrl + "/" + DATE;
        Response put = HypermediaTestSupport.putJson(goalUrl, Map.of(
                "caloriesGoal", 2500,
                "proteinGoal", 160,
                "carbsGoal", 300,
                "fatGoal", 70
        ));
        assertEquals(204, put.statusCode());
        assertNotNull(HypermediaTestSupport.link(put, "getGoal"));
        assertNotNull(HypermediaTestSupport.link(put, "deleteGoal"));
    }

    @Test
    void get_goal_by_date_returns_self_in_body_and_action_links_in_header() {
        // ensure it exists
        Response root = HypermediaTestSupport.getRoot();
        String goalsUrl = HypermediaTestSupport.link(root, "getAllGoals");
        HypermediaTestSupport.putJson(goalsUrl + "/" + DATE, Map.of(
                "caloriesGoal", 2000,
                "proteinGoal", 120,
                "carbsGoal", 250,
                "fatGoal", 60
        ));

        Response get = HypermediaTestSupport.get(goalsUrl + "/" + DATE);
        assertEquals(200, get.statusCode());
        HypermediaTestSupport.assertSelfHeader(get);
        HypermediaTestSupport.assertNoLinksObjectInBody(get.jsonPath().get("links"));
        HypermediaTestSupport.assertSelfInBody(get.jsonPath().getMap("data.links"));

        var rels = HypermediaTestSupport.relToUrl(get);
        assertTrue(rels.containsKey("getGoal"));
        assertTrue(rels.containsKey("updateGoal"));
        assertTrue(rels.containsKey("deleteGoal"));
    }

    @Test
    void delete_goal_by_date_reachable_via_link_header() {
        Response root = HypermediaTestSupport.getRoot();
        String goalsUrl = HypermediaTestSupport.link(root, "getAllGoals");
        HypermediaTestSupport.putJson(goalsUrl + "/" + DATE, Map.of(
                "caloriesGoal", 1800,
                "proteinGoal", 100,
                "carbsGoal", 220,
                "fatGoal", 50
        ));

        Response get = HypermediaTestSupport.get(goalsUrl + "/" + DATE);
        String deleteUrl = HypermediaTestSupport.link(get, "deleteGoal");

        Response deleted = HypermediaTestSupport.delete(deleteUrl);
        assertEquals(204, deleted.statusCode());
    }

    @Test
    void get_goals_pagination_provides_next_and_prev_when_applicable() {
        // create multiple goals via PUT
        Response root = HypermediaTestSupport.getRoot();
        String goalsUrl = HypermediaTestSupport.link(root, "getAllGoals");
        for (int i = 1; i <= 3; i++) {
            String d = "2025-12-" + (20 + i);
            Response put = HypermediaTestSupport.putJson(goalsUrl + "/" + d, Map.of(
                    "caloriesGoal", 2000 + i,
                    "proteinGoal", 100 + i,
                    "carbsGoal", 200 + i,
                    "fatGoal", 50 + i
            ));
            assertEquals(204, put.statusCode());
        }

        Response page0 = HypermediaTestSupport.get(goalsUrl + "?page=0&size=2");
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
    void get_goals_filtering_by_from_to_works_and_template_exists() {
        Response root = HypermediaTestSupport.getRoot();
        String template = HypermediaTestSupport.link(root, "getAllGoalsTemplate");
        assertTrue(template.contains("{?from"));

        String goalsUrl = HypermediaTestSupport.link(root, "getAllGoals");
        Response filtered = HypermediaTestSupport.get(goalsUrl + "?from=2025-12-01&to=2025-12-31&page=0&size=50");
        assertEquals(200, filtered.statusCode());
    }
}
