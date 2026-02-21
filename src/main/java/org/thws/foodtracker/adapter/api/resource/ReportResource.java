package org.thws.foodtracker.adapter.api.resource;

import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import jakarta.ws.rs.core.EntityTag;
import org.thws.foodtracker.adapter.api.caching.ETagService;
import org.thws.foodtracker.adapter.api.dto.ApiEnvelope;
import org.thws.foodtracker.adapter.api.hypermedia.LinkBuilder;
import org.thws.foodtracker.application.port.in.DailyReportUseCase;

import java.time.LocalDate;

@Path("/demo/api/report")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
public class ReportResource {

    @Inject DailyReportUseCase reportUseCase;
    @Inject
    LinkBuilder links;

    @Inject
    ETagService etagService;

    @Context
    HttpHeaders httpHeaders;

    public static final class DailyReportItem {
        public String date;
        public double calories;
        public double protein;
        public double carbs;
        public double fat;
        public Double caloriesGoal;
        public Double proteinGoal;
        public Double carbsGoal;
        public Double fatGoal;
        public java.util.Map<String, String> links;
    }

    @GET
    @Path("/daily")
    @CacheResult(cacheName = "daily-report")
    public Response daily(@QueryParam("date") String date, @Context UriInfo uriInfo) {
        if (date == null || date.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ApiEnvelope.ErrorResponse("Missing query param 'date' (yyyy-MM-dd)"))
                    .build();
        }

        LocalDate d = LocalDate.parse(date);
        var s = reportUseCase.view(d);

        DailyReportItem item = new DailyReportItem();
        item.date = s.date.toString();
        item.calories = s.calories;
        item.protein = s.protein;
        item.carbs = s.carbs;
        item.fat = s.fat;
        item.caloriesGoal = s.targetCalories;
        item.proteinGoal = s.targetProtein;
        item.carbsGoal = s.targetCarbs;
        item.fatGoal = s.targetFat;

        String reportUrl = links.dailyReport(uriInfo, item.date);
        // Single resources must include self in the body (and also via RFC Link header).
        item.links = links.mapWithSelf(reportUrl);
        var env = new ApiEnvelope.Envelope<>(item, null);

        String ifNoneMatch = httpHeaders.getHeaderString(HttpHeaders.IF_NONE_MATCH);
        EntityTag tag = etagService.tagFor(env);
        boolean notModified = etagService.matchesIfNoneMatch(ifNoneMatch, tag);

        return (notModified ? Response.notModified() : Response.ok(env))
                .tag(tag)
                .header("Cache-Control", "private, max-age=30")
                .header(HttpHeaders.LINK, links.linkHeader(reportUrl, "self"))
                .header(HttpHeaders.LINK, links.linkHeader(reportUrl, "getDailyReport"))
                .header(HttpHeaders.LINK, links.linkHeader(links.foods(uriInfo), "getAllFoods"))
                .header(HttpHeaders.LINK, links.linkHeader(links.foods(uriInfo), "createFood"))
                .header(HttpHeaders.LINK, links.linkHeader(links.mealsByDate(uriInfo, item.date), "getAllMeals"))
                .header(HttpHeaders.LINK, links.linkHeader(links.goalsByDate(uriInfo, item.date), "getGoal"))
                .header(HttpHeaders.LINK, links.linkHeader(links.goalsByDate(uriInfo, item.date), "updateGoal"))
                .build();
    }
}
