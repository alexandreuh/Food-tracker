package org.thws.foodtracker.hypermedia;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
public class ReportEndpointTest {

    private static String expandDateTemplate(String templateUrl, String date) {
        // expects something like: http://localhost:8080/demo/api/report/daily{?date}
        if (!templateUrl.contains("{?date}")) {
            return templateUrl;
        }
        return templateUrl.replace("{?date}", "?date=" + date);
    }

    @Test
    void get_daily_report_requires_date_query_param() {
        Response root = HypermediaTestSupport.getRoot();
        String reportUrl = HypermediaTestSupport.link(root, "getDailyReport");

        Response bad = HypermediaTestSupport.get(reportUrl);
        assertEquals(400, bad.statusCode());
    }

    @Test
    void get_daily_report_via_template_returns_self_in_body_and_links_in_header() {
        Response root = HypermediaTestSupport.getRoot();
        String template = HypermediaTestSupport.link(root, "getDailyReportTemplate");
        assertTrue(template.contains("{?date}"));

        String url = expandDateTemplate(template, "2025-12-28");

        Response ok = HypermediaTestSupport.get(url);
        assertEquals(200, ok.statusCode());

        HypermediaTestSupport.assertSelfHeader(ok);
        HypermediaTestSupport.assertSelfInBody(ok.jsonPath().getMap("data.links"));

        var rels = HypermediaTestSupport.relToUrl(ok);
        assertTrue(rels.containsKey("getDailyReport"));
        assertTrue(rels.containsKey("getAllFoods"));
        assertTrue(rels.containsKey("getAllMeals"));
        assertTrue(rels.containsKey("getGoal"));
        assertTrue(rels.containsKey("updateGoal"));
    }
}
