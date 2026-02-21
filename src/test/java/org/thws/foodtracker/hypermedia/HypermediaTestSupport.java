package org.thws.foodtracker.hypermedia;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test helper for the professor-style RFC Link headers:
 *   Link: <http://localhost:8080/demo/api/foods>;rel="getAllFoods";type="application/json"
 */
public final class HypermediaTestSupport {

    private HypermediaTestSupport() {}

    private static final Pattern LINK_PATTERN =
            Pattern.compile("<([^>]+)>;rel=\"([^\"]+)\";type=\"application/json\"");

    public static Response getRoot() {
        return RestAssured.given()
                .when().get("/demo/api")
                .then().statusCode(200)
                .extract().response();
    }

    /**
     * Returns a map rel -> absolute URL from the Link headers.
     */
    public static Map<String, String> relToUrl(Response r) {
        Map<String, String> map = new HashMap<>();
        List<String> values = r.getHeaders().getValues("Link");
        for (String v : values) {
            // Some servers/libraries concatenate multiple Link headers into a single comma-separated header line.
            // Therefore, we must support both: one link per header line and multiple links in one line.
            Matcher m = LINK_PATTERN.matcher(v);
            while (m.find()) {
                String url = m.group(1);
                String rel = m.group(2);
                map.put(rel, url);
            }
        }
        return map;
    }

    public static String link(Response r, String rel) {
        String url = relToUrl(r).get(rel);
        assertNotNull(url, "Missing Link header rel=\"" + rel + "\"");
        return url;
    }

    /**
     * RestAssured expects relative URLs. Convert absolute URL -> path + query.
     */
    public static String toPathAndQuery(String absoluteUrl) {
        URI u = URI.create(absoluteUrl);
        String path = u.getRawPath();
        if (u.getRawQuery() != null && !u.getRawQuery().isBlank()) {
            path += "?" + u.getRawQuery();
        }
        return path;
    }

    public static Response get(String absoluteUrl) {
        return RestAssured.given()
                .when().get(toPathAndQuery(absoluteUrl))
                .then().extract().response();
    }

    public static Response getWithIfNoneMatch(String absoluteUrl, String etag) {
        return RestAssured.given()
                .header("If-None-Match", etag)
                .when().get(toPathAndQuery(absoluteUrl))
                .then().extract().response();
    }


    public static Response delete(String absoluteUrl) {
        return RestAssured.given()
                .when().delete(toPathAndQuery(absoluteUrl))
                .then().extract().response();
    }

    public static Response postJson(String absoluteUrl, Object body) {
        return RestAssured.given()
                .contentType(ContentType.JSON)
                .body(body)
                .when().post(toPathAndQuery(absoluteUrl))
                .then().extract().response();
    }

    /** Convenience alias used by some tests. */
    public static Response post(String absoluteUrl, Object body) {
        return postJson(absoluteUrl, body);
    }

    public static Response putJson(String absoluteUrl, Object body) {
        return RestAssured.given()
                .contentType(ContentType.JSON)
                .body(body)
                .when().put(toPathAndQuery(absoluteUrl))
                .then().extract().response();
    }

    public static Response putJsonWithIfMatch(String absoluteUrl, Object body, String etag) {
        return RestAssured.given()
                .contentType(ContentType.JSON)
                .header("If-Match", etag)
                .body(body)
                .when().put(toPathAndQuery(absoluteUrl))
                .then().extract().response();
    }

    /** Convenience alias used by some tests. */
    public static Response put(String absoluteUrl, Object body) {
        return putJson(absoluteUrl, body);
    }

    public static Response putWithIfMatch(String absoluteUrl, Object body, String etag) {
        return putJsonWithIfMatch(absoluteUrl, body, etag);
    }

    public static long idFromLocation(Response r) {
        String location = r.getHeader("Location");
        assertNotNull(location, "Missing Location header");
        URI u = URI.create(location);
        String[] parts = u.getPath().split("/");
        return Long.parseLong(parts[parts.length - 1]);
    }

    public static void assertEtagPresent(Response r) {
        String etag = r.getHeader("ETag");
        assertNotNull(etag, "Missing ETag header");
        assertFalse(etag.isBlank(), "ETag must not be blank");
    }

    public static void assertSelfHeader(Response r) {
        String url = relToUrl(r).get("self");
        assertNotNull(url, "Missing Link header rel=\"self\"");
        assertFalse(url.isBlank(), "self URL must not be blank");
    }

    public static void assertNoSelfInBody(Map<String, ?> links) {
        if (links == null) return;
        assertFalse(links.containsKey("self"), "Self link must not be in the body");
    }

    public static void assertSelfInBody(Map<String, ?> links) {
        assertNotNull(links, "Missing links object in body");
        assertTrue(links.containsKey("self"), "Missing self link in body");
        Object url = links.get("self");
        assertNotNull(url, "self link must not be null");
        assertFalse(url.toString().isBlank(), "self link must not be blank");
    }

    public static void assertNoLinksObjectInBody(Object links) {
        assertNull(links, "links object must be omitted when no links exist");
    }
}
