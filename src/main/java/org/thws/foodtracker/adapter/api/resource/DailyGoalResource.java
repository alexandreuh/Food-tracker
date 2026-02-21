package org.thws.foodtracker.adapter.api.resource;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import jakarta.ws.rs.core.EntityTag;
import com.fasterxml.jackson.annotation.JsonAlias;
import org.thws.foodtracker.adapter.api.caching.ETagService;
import org.thws.foodtracker.adapter.api.dto.ApiEnvelope;
import org.thws.foodtracker.adapter.api.hypermedia.LinkBuilder;
import org.thws.foodtracker.application.port.in.DailyGoalUseCase;
import org.thws.foodtracker.domain.model.DailyGoal;

import java.time.LocalDate;

@Path("/demo/api/goals")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class DailyGoalResource {

    @Inject DailyGoalUseCase goalUseCase;
    @Inject
    LinkBuilder links;

    @Inject
    ETagService etagService;

    public static final class PutGoalRequest {
        @NotNull
        @PositiveOrZero
        @JsonAlias({"targetCalories", "kcalGoal"})
        public Double caloriesGoal;

        @NotNull
        @PositiveOrZero
        @JsonAlias({"targetProtein", "proteinGoal"})
        public Double proteinGoal;

        @NotNull
        @PositiveOrZero
        @JsonAlias({"targetCarbs", "carbsGoal"})
        public Double carbsGoal;

        @NotNull
        @PositiveOrZero
        @JsonAlias({"targetFat", "fatGoal"})
        public Double fatGoal;
    }

    public static final class GoalItem {
        public String date;
        public double caloriesGoal;
        public double proteinGoal;
        public double carbsGoal;
        public double fatGoal;
        public java.util.Map<String, String> links;
    }

    @GET
    public Response list(@QueryParam("from") String from,
                         @QueryParam("to") String to,
                         @QueryParam("page") @DefaultValue("0") int page,
                         @QueryParam("size") @DefaultValue("50") int size,
                         @HeaderParam("If-None-Match") String ifNoneMatch,
                         @Context UriInfo uriInfo) {
        if (page < 0) page = 0;
        if (size <= 0 || size > 200) size = 50;

        LocalDate fromDate = (from == null || from.isBlank()) ? null : LocalDate.parse(from);
        LocalDate toDate = (to == null || to.isBlank()) ? null : LocalDate.parse(to);

        var goalsPlusOne = goalUseCase.list(fromDate, toDate, page, size + 1);
        boolean hasNext = goalsPlusOne.size() > size;
        var goals = hasNext ? goalsPlusOne.subList(0, size) : goalsPlusOne;

        var items = goals.stream().map(g -> toItem(g, uriInfo)).toList();

        // Collection itself has no links in the body.

        String goalsUrl = links.goals(uriInfo);
        String templateUrl = links.goalsQueryTemplate(uriInfo);

        String selfUrl = uriInfo.getRequestUri().toString();

        var entity = new ApiEnvelope.CollectionEnvelope<>(items, null);
        EntityTag tag = etagService.tagFor(entity);
        boolean notModified = etagService.matchesIfNoneMatch(ifNoneMatch, tag);

        Response.ResponseBuilder rb = (notModified ? Response.notModified() : Response.ok(entity))
                .tag(tag)
                .header("Cache-Control", "private, max-age=30")
                .header(HttpHeaders.LINK, links.linkHeader(selfUrl, "self"))
                .header(HttpHeaders.LINK, links.linkHeader(goalsUrl, "getAllGoals"))
                .header(HttpHeaders.LINK, links.linkHeader(goalsUrl, "createGoal"))
                .header(HttpHeaders.LINK, links.linkHeader(templateUrl, "getAllGoalsTemplate"));

        if (page > 0) {
            rb.header(HttpHeaders.LINK, links.linkHeader(buildGoalsPageUrl(uriInfo, from, to, page - 1, size), "prev"));
        }
        if (hasNext) {
            rb.header(HttpHeaders.LINK, links.linkHeader(buildGoalsPageUrl(uriInfo, from, to, page + 1, size), "next"));
        }
        return rb.build();
    }

    @GET
    @Path("/{date}")
    public Response get(@PathParam("date") String date,
                        @HeaderParam("If-None-Match") String ifNoneMatch,
                        @Context UriInfo uriInfo) {
        var d = LocalDate.parse(date);
        var opt = goalUseCase.get(d);

        // Collection itself has no links in the body. For the single view we also omit
        // any additional body links; self is inside the item (links.self) plus Link header.
        var bodyLinks = links.map();

        String goalUrl = links.goalsByDate(uriInfo, date);
        String goalsUrl = links.goals(uriInfo);
        String mealsByDateUrl = links.mealsByDate(uriInfo, date);
        String reportUrl = links.dailyReport(uriInfo, date);

        if (opt.isPresent()) {
            GoalItem item = toItem(opt.get(), uriInfo);
            var env = new ApiEnvelope.Envelope<>(item, bodyLinks);

            EntityTag tag = etagService.tagFor(env);
            boolean notModified = etagService.matchesIfNoneMatch(ifNoneMatch, tag);

            return (notModified ? Response.notModified() : Response.ok(env))
                    .tag(tag)
                    .header("Cache-Control", "private, max-age=60")
                    .header(HttpHeaders.LINK, links.linkHeader(goalUrl, "self"))
                    .header(HttpHeaders.LINK, links.linkHeader(goalsUrl, "getAllGoals"))
                    .header(HttpHeaders.LINK, links.linkHeader(goalsUrl, "createGoal"))
                    .header(HttpHeaders.LINK, links.linkHeader(goalUrl, "getGoal"))
                    .header(HttpHeaders.LINK, links.linkHeader(goalUrl, "deleteGoal"))
                    .header(HttpHeaders.LINK, links.linkHeader(mealsByDateUrl, "getMealsByDate"))
                    .header(HttpHeaders.LINK, links.linkHeader(reportUrl, "getDailyReport"))
                    .build();
        }

        // Not found
        return Response.status(Response.Status.NOT_FOUND)
                .entity(new ApiEnvelope.ErrorResponse("Goal not found: " + date))
                .build();
    }


    @PUT
    @Path("/{date}")
    public Response setOrUpdate(@PathParam("date") String date,
                                @HeaderParam("If-Match") String ifMatch,
                                @Valid PutGoalRequest req,
                                @Context UriInfo uriInfo) {
        var d = LocalDate.parse(date);

        // Unit25: prevent lost updates via conditional PUT (If-Match).
        // Only enforce If-Match when the goal already exists (i.e., an update).
        var currentOpt = goalUseCase.get(d);
        if (currentOpt.isPresent()) {
            var currentEnv = new ApiEnvelope.Envelope<>(toItem(currentOpt.get(), uriInfo), null);
            EntityTag currentTag = etagService.tagFor(currentEnv);

            if (ifMatch == null || ifMatch.isBlank()) {
                return Response.status(428)
                        .tag(currentTag)
                        .entity(new ApiEnvelope.ErrorResponse("Missing required header: If-Match"))
                        .build();
            }
            if (!etagService.matchesIfMatch(ifMatch, currentTag)) {
                return Response.status(Response.Status.PRECONDITION_FAILED)
                        .tag(currentTag)
                        .entity(new ApiEnvelope.ErrorResponse("ETag does not match current resource version"))
                        .build();
            }
        }
        goalUseCase.setOrUpdate(d, req.caloriesGoal, req.proteinGoal, req.carbsGoal, req.fatGoal);

        String goalUrl = links.goalsByDate(uriInfo, date);
        return Response.noContent()
                .header(HttpHeaders.LINK, links.linkHeader(goalUrl, "self"))
                .header(HttpHeaders.LINK, links.linkHeader(goalUrl, "getGoal"))
                .header(HttpHeaders.LINK, links.linkHeader(goalUrl, "deleteGoal"))
                .build();
    }

    @DELETE
    @Path("/{date}")
    public Response delete(@PathParam("date") String date, @Context UriInfo uriInfo) {
        goalUseCase.delete(LocalDate.parse(date));

        // 204: optional Navigation über Link Header
        String goalsUrl = links.goals(uriInfo);
        String selfUrl = uriInfo.getRequestUri().toString();
        return Response.noContent()
                .header(HttpHeaders.LINK, links.linkHeader(selfUrl, "self"))
                .header(HttpHeaders.LINK, links.linkHeader(goalsUrl, "getAllGoals"))
                .header(HttpHeaders.LINK, links.linkHeader(goalsUrl, "createGoal"))
                .header(HttpHeaders.LINK, links.linkHeader(links.root(uriInfo), "root"))
                .build();
    }

    private GoalItem toItem(DailyGoal g, UriInfo uriInfo) {
        GoalItem i = new GoalItem();
        i.date = g.getDate().toString();
        i.caloriesGoal = g.getTargetCalories();
        i.proteinGoal = g.getTargetProtein();
        i.carbsGoal = g.getTargetCarbs();
        i.fatGoal = g.getTargetFat();
        // Items must include self in the body (and also via RFC Link header).
        i.links = links.mapWithSelf(links.goalsByDate(uriInfo, i.date));
        return i;
    }

    private String buildGoalsPageUrl(UriInfo uriInfo, String from, String to, int page, int size) {
        UriBuilder b = UriBuilder.fromUri(links.goals(uriInfo));
        if (from != null && !from.isBlank()) b.queryParam("from", from);
        if (to != null && !to.isBlank()) b.queryParam("to", to);
        b.queryParam("page", page);
        b.queryParam("size", size);
        return b.build().toString();
    }
}
