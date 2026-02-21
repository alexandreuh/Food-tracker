package org.thws.foodtracker.hypermedia;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
public class RootEndpointTest {

    @Test
    void get_root_returns_self_and_link_headers() {
        Response root = HypermediaTestSupport.getRoot();

        // Root must return 200 with NO body
        assertTrue(root.getBody().asString().isBlank());

        // Self must be advertised via headers
        HypermediaTestSupport.assertSelfHeader(root);

        // Must advertise core entry points
        var rels = HypermediaTestSupport.relToUrl(root);
        assertTrue(rels.containsKey("getAllFoods"));
        assertTrue(rels.containsKey("createFood"));
        assertTrue(rels.containsKey("getAllMeals"));
        assertTrue(rels.containsKey("createMeal"));
        assertTrue(rels.containsKey("getAllGoals"));
        assertTrue(rels.containsKey("getDailyReport"));

        // Template rels for filtering/pagination
        assertTrue(rels.containsKey("getAllFoodsTemplate"));
        assertTrue(rels.containsKey("getAllMealsTemplate"));
        assertTrue(rels.containsKey("getAllGoalsTemplate"));
        assertTrue(rels.containsKey("getDailyReportTemplate"));

        // Template URLs should contain RFC6570 variables
        assertTrue(rels.get("getAllFoodsTemplate").contains("{"));
        assertTrue(rels.get("getAllMealsTemplate").contains("{"));
        assertTrue(rels.get("getAllGoalsTemplate").contains("{"));
        assertTrue(rels.get("getDailyReportTemplate").contains("{"));
    }
}
