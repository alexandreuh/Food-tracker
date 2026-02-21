package org.thws.foodtracker.adapter.api.resource;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.thws.foodtracker.adapter.api.hypermedia.LinkBuilder;

/**
 * Dispatcher endpoint (API entry point).
 *
 * Requirements:
 * - Root must return HTTP 200 with NO body.
 * - Self link must always be provided via RFC Link headers.
 */
@Path("/demo/api")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
public class DispatcherResource {

    @Inject
    LinkBuilder links;

    @GET
    public Response index(@Context UriInfo uriInfo) {
        String selfUrl = links.root(uriInfo);

        String foodsUrl = links.foods(uriInfo);
        String mealsUrl = links.meals(uriInfo);
        String goalsUrl = links.goals(uriInfo);
        String reportUrl = links.path(uriInfo, "report/daily");

        String foodsTemplate = links.foodsTemplate(uriInfo);
        String mealsTemplate = links.mealsTemplate(uriInfo);
        String goalsTemplate = links.goalsQueryTemplate(uriInfo);
        String reportTemplate = links.dailyReportTemplate(uriInfo);

        // 200 OK, no entity/body. Navigation exclusively via Link headers.
        return Response.ok()
                .header(HttpHeaders.LINK, links.linkHeader(selfUrl, "self"))
                .header(HttpHeaders.LINK, links.linkHeader(foodsUrl, "getAllFoods"))
                .header(HttpHeaders.LINK, links.linkHeader(foodsUrl, "createFood"))
                .header(HttpHeaders.LINK, links.linkHeader(foodsTemplate, "getAllFoodsTemplate"))
                .header(HttpHeaders.LINK, links.linkHeader(mealsUrl, "getAllMeals"))
                .header(HttpHeaders.LINK, links.linkHeader(mealsUrl, "createMeal"))
                .header(HttpHeaders.LINK, links.linkHeader(mealsTemplate, "getAllMealsTemplate"))
                .header(HttpHeaders.LINK, links.linkHeader(goalsUrl, "getAllGoals"))
                .header(HttpHeaders.LINK, links.linkHeader(goalsUrl, "createGoal"))
                .header(HttpHeaders.LINK, links.linkHeader(goalsTemplate, "getAllGoalsTemplate"))
                .header(HttpHeaders.LINK, links.linkHeader(reportUrl, "getDailyReport"))
                .header(HttpHeaders.LINK, links.linkHeader(reportTemplate, "getDailyReportTemplate"))
                .build();
    }
}
