package org.thws.foodtracker.adapter.api.hypermedia;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.core.UriBuilder;
import jakarta.ws.rs.core.UriInfo;

import java.util.LinkedHashMap;
import java.util.Map;

@ApplicationScoped
public class LinkBuilder {

    /**
     * API base path required by the professor's URL scheme.
     * Example: http://localhost:8080/demo/api/foods
     */
    public static final String API_BASE = "demo/api";

    public Map<String, String> map() {
        return new LinkedHashMap<>();
    }

    /**
     * Convenience helper for embedding a self-link inside response bodies.
     * Some resources require the self-link in the body (in addition to the RFC Link header).
     */
    public Map<String, String> mapWithSelf(String selfUrl) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("self", selfUrl);
        return m;
    }

    private UriBuilder apiBase(UriInfo uriInfo) {
        return uriInfo.getBaseUriBuilder().path(API_BASE);
    }

    public String root(UriInfo uriInfo) {
        return apiBase(uriInfo).build().toString();
    }

    public String path(UriInfo uriInfo, String path) {
        return apiBase(uriInfo).path(path).build().toString();
    }

    public String foods(UriInfo uriInfo) {
        return apiBase(uriInfo).path("foods").build().toString();
    }

    /**
     * URI template for filtering + pagination.
     * Example: http://localhost:8080/demo/api/foods{?name,page,size}
     */
    public String foodsTemplate(UriInfo uriInfo) {
        return foods(uriInfo) + "{?name,page,size}";
    }

    public String food(UriInfo uriInfo, long id) {
        return apiBase(uriInfo).path("foods").path(Long.toString(id)).build().toString();
    }

    public String mealsTemplate(UriInfo uriInfo) {
        // Filtering + pagination template: /meals{?date,mealType,page,size}
        return apiBase(uriInfo).path("meals").build().toString() + "{?date,mealType,page,size}";
    }

    public String meals(UriInfo uriInfo) {
        return apiBase(uriInfo).path("meals").build().toString();
    }

    public String mealsByDate(UriInfo uriInfo, String dateIso) {
        UriBuilder b = apiBase(uriInfo).path("meals").queryParam("date", dateIso);
        return b.build().toString();
    }

    public String meal(UriInfo uriInfo, long id) {
        return apiBase(uriInfo).path("meals").path(Long.toString(id)).build().toString();
    }

    public String mealEntries(UriInfo uriInfo, long mealId) {
        return apiBase(uriInfo).path("meals").path(Long.toString(mealId)).path("entries").build().toString();
    }

    /**
     * Pagination template for a meal's entries.
     * Example: http://localhost:8080/demo/api/meals/1/entries{?page,size}
     */
    public String mealEntriesTemplate(UriInfo uriInfo, long mealId) {
        return mealEntries(uriInfo, mealId) + "{?page,size}";
    }

    public String mealEntry(UriInfo uriInfo, long mealId, long entryId) {
        return apiBase(uriInfo)
                .path("meals").path(Long.toString(mealId))
                .path("entries").path(Long.toString(entryId))
                .build().toString();
    }

    public String goalsTemplate(UriInfo uriInfo) {
        // Item template (path-style) required by the professor's scheme
        return apiBase(uriInfo).path("goals").build().toString() + "/{date}";
    }

    public String goals(UriInfo uriInfo) {
        return apiBase(uriInfo).path("goals").build().toString();
    }

    /**
     * Filtering + pagination template for goals.
     * Example: http://localhost:8080/demo/api/goals{?from,to,page,size}
     */
    public String goalsQueryTemplate(UriInfo uriInfo) {
        return apiBase(uriInfo).path("goals").build().toString() + "{?from,to,page,size}";
    }

    public String goalsByDate(UriInfo uriInfo, String dateIso) {
        return apiBase(uriInfo).path("goals").path(dateIso).build().toString();
    }

    public String goalDelete(UriInfo uriInfo, String dateIso) {
        return apiBase(uriInfo).path("goals").path(dateIso).build().toString();
    }

    public String dailyReportTemplate(UriInfo uriInfo) {
        return apiBase(uriInfo).path("report").path("daily").build().toString() + "{?date}";
    }

    public String dailyReport(UriInfo uriInfo, String dateIso) {
        return apiBase(uriInfo).path("report").path("daily").queryParam("date", dateIso).build().toString();
    }

    // Link Header helper required by the professor's scheme.
    // The professor expects one Link header per relation.
    // Example:
    //   <http://localhost:8080/demo/api/foods>;rel="getAllFoods";type="application/json"
    public String linkHeader(String url, String rel) {
        return "<" + url + ">;rel=\"" + rel + "\";type=\"application/json\"";
    }
}
