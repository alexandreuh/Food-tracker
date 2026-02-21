package org.thws.foodtracker.adapter.api.resource;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import jakarta.ws.rs.core.EntityTag;
import com.fasterxml.jackson.annotation.JsonAlias;
import org.thws.foodtracker.adapter.api.caching.ETagService;
import org.thws.foodtracker.adapter.api.dto.ApiEnvelope;
import org.thws.foodtracker.adapter.api.hypermedia.LinkBuilder;
import org.thws.foodtracker.application.port.in.MealUseCase;
import org.thws.foodtracker.domain.model.Meal;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@Path("/demo/api/meals")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MealResource {

    @Inject MealUseCase mealUseCase;
    @Inject
    LinkBuilder links;

    @Inject
    ETagService etagService;

    public static final class CreateMealRequest {
        @NotBlank
        public String date; // yyyy-MM-dd

        /**
         * API contract uses "mealType" (see portfolio plan). We still accept legacy "type" as an alias.
         */
        @NotBlank
        @JsonAlias({"type"})
        public String mealType; // BREAKFAST/LUNCH/DINNER/SNACK
    }

    public static final class UpdateMealRequest {
        public String date; // yyyy-MM-dd, nullable

        /**
         * Nullable: partial update via PUT (client may send only fields to change).
         * Accept legacy "type" as an alias.
         */
        @JsonAlias({"type"})
        public String mealType; // enum name, nullable
    }

    public static final class MealItem {
        public Long id;
        public String date;
        public String type;
        public java.util.Map<String, String> links;
    }

    @POST
    public Response create(@Valid CreateMealRequest req, @Context UriInfo uriInfo) {

        var date = LocalDate.parse(req.date);
        var type = Meal.MealType.valueOf(req.mealType);

        var created = mealUseCase.create(date, type);

        String mealUrl = links.meal(uriInfo, created.getId());
        String mealsUrl = links.path(uriInfo, "meals");

        URI location = URI.create(mealUrl);
        return Response.created(location)
                .header(HttpHeaders.LINK, links.linkHeader(mealsUrl, "getAllMeals"))
                .header(HttpHeaders.LINK, links.linkHeader(mealsUrl, "createMeal"))
                .header(HttpHeaders.LINK, links.linkHeader(mealUrl, "getMeal"))
                            .header(HttpHeaders.LINK, links.linkHeader(mealUrl, "updateMeal"))
                .build();
    }


    @GET
    public Response list(@QueryParam("date") String date,
                         @QueryParam("mealType") String mealType,
                         @QueryParam("page") @DefaultValue("0") int page,
                         @QueryParam("size") @DefaultValue("50") int size,
                         @HeaderParam("If-None-Match") String ifNoneMatch,
                         @Context UriInfo uriInfo) {
        if (page < 0) page = 0;
        if (size <= 0 || size > 200) size = 50;

        LocalDate d = (date == null || date.isBlank()) ? null : LocalDate.parse(date);
        Meal.MealType t = (mealType == null || mealType.isBlank()) ? null : Meal.MealType.valueOf(mealType);

        // Fetch one extra element to know whether there is a next page.
        List<Meal> mealsPlusOne = mealUseCase.list(d, t, page, size + 1);
        boolean hasNext = mealsPlusOne.size() > size;
        List<Meal> meals = hasNext ? mealsPlusOne.subList(0, size) : mealsPlusOne;

        var items = meals.stream().map(m -> toItem(m, uriInfo)).toList();

        // Collection itself has no links in the body.
        var env = new ApiEnvelope.CollectionEnvelope<>(items, null);

        String mealsUrl = links.meals(uriInfo);
        String templateUrl = links.mealsTemplate(uriInfo);

        String selfUrl = uriInfo.getRequestUri().toString();
        EntityTag tag = etagService.tagFor(env);
        boolean notModified = etagService.matchesIfNoneMatch(ifNoneMatch, tag);
        Response.ResponseBuilder rb = (notModified ? Response.notModified() : Response.ok(env))
                .tag(tag)
                .header("Cache-Control", "private, max-age=30")
                .header(HttpHeaders.LINK, links.linkHeader(selfUrl, "self"))
                .header(HttpHeaders.LINK, links.linkHeader(mealsUrl, "getAllMeals"))
                .header(HttpHeaders.LINK, links.linkHeader(mealsUrl, "createMeal"))
                .header(HttpHeaders.LINK, links.linkHeader(templateUrl, "getAllMealsTemplate"));

        if (page > 0) {
            rb.header(HttpHeaders.LINK, links.linkHeader(buildMealsPageUrl(uriInfo, date, mealType, page - 1, size), "prev"));
        }
        if (hasNext) {
            rb.header(HttpHeaders.LINK, links.linkHeader(buildMealsPageUrl(uriInfo, date, mealType, page + 1, size), "next"));
        }
        return rb.build();
    }

    @GET
    @Path("/{id}")
    public Response get(@PathParam("id") long id,
                        @HeaderParam("If-None-Match") String ifNoneMatch,
                        @Context UriInfo uriInfo) {
        return mealUseCase.getById(id)
                .map(m -> {
                    var env = new ApiEnvelope.Envelope<>(toItem(m, uriInfo), null);
                    String mealUrl = links.meal(uriInfo, id);
                    String mealsUrl = links.path(uriInfo, "meals");
                    String entriesUrl = links.mealEntries(uriInfo, id);
                    EntityTag tag = etagService.tagFor(env);
                    boolean notModified = etagService.matchesIfNoneMatch(ifNoneMatch, tag);
                    return (notModified ? Response.notModified() : Response.ok(env))
                            .tag(tag)
                            .header("Cache-Control", "private, max-age=60")
                            .header(HttpHeaders.LINK, links.linkHeader(mealUrl, "self"))
                            .header(HttpHeaders.LINK, links.linkHeader(mealsUrl, "getAllMeals"))
                            .header(HttpHeaders.LINK, links.linkHeader(mealsUrl, "createMeal"))
                            .header(HttpHeaders.LINK, links.linkHeader(mealUrl, "getMeal"))
                            // required so clients can discover PUT via hypermedia
                            .header(HttpHeaders.LINK, links.linkHeader(mealUrl, "updateMeal"))
                            .header(HttpHeaders.LINK, links.linkHeader(mealUrl, "deleteMeal"))
                            .header(HttpHeaders.LINK, links.linkHeader(entriesUrl, "getAllEntries"))
                            .header(HttpHeaders.LINK, links.linkHeader(entriesUrl, "createEntry"))
                            .build();
                })
                .orElseGet(() -> Response.status(Response.Status.NOT_FOUND)
                        .entity(new ApiEnvelope.ErrorResponse("Meal not found: " + id))
                        .build());
    }

    
    @PUT
    @Path("/{id}")
    public Response update(@PathParam("id") long id,
                           @HeaderParam("If-Match") String ifMatch,
                           UpdateMealRequest request,
                           @Context UriInfo uriInfo) {

        // Unit25: prevent lost updates via conditional PUT (If-Match).
        var currentOpt = mealUseCase.getById(id);
        if (currentOpt.isEmpty()) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ApiEnvelope.ErrorResponse("Meal not found: " + id))
                    .build();
        }

        var currentEnv = new ApiEnvelope.Envelope<>(toItem(currentOpt.get(), uriInfo), null);
        EntityTag currentTag = etagService.tagFor(currentEnv);

        if (ifMatch == null || ifMatch.isBlank()) {
            return Response.status(428) // Precondition Required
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

        // Update command expects "type" as enum-name string; our API field is "mealType".
        mealUseCase.update(new MealUseCase.UpdateMealCommand(id, request.date, request.mealType));

        String self = links.meal(uriInfo, id);
        Response.ResponseBuilder rb = Response.noContent();
        rb.header(HttpHeaders.LINK, links.linkHeader(self, "self"));
        rb.header(HttpHeaders.LINK, links.linkHeader(self, "getMeal"));
        rb.header(HttpHeaders.LINK, links.linkHeader(self, "updateMeal"));
        rb.header(HttpHeaders.LINK, links.linkHeader(self, "deleteMeal"));
        rb.header(HttpHeaders.LINK, links.linkHeader(links.meals(uriInfo), "getAllMeals"));
        return rb.build();
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") long id, @Context UriInfo uriInfo) {
        // 204 No Content
        // Für Navigation: Client nutzt Links aus vorherigen Responses (z.B. collectionByDate, dailyReport)
        mealUseCase.delete(id);

        String selfUrl = uriInfo.getRequestUri().toString();
        String mealsUrl = links.path(uriInfo, "meals");
        return Response.noContent()
                .header(HttpHeaders.LINK, links.linkHeader(selfUrl, "self"))
                .header(HttpHeaders.LINK, links.linkHeader(mealsUrl, "getAllMeals"))
                .header(HttpHeaders.LINK, links.linkHeader(mealsUrl, "createMeal"))
                .header(HttpHeaders.LINK, links.linkHeader(links.root(uriInfo), "root"))
                .build();
    }

    private MealItem toItem(Meal m, UriInfo uriInfo) {
        MealItem i = new MealItem();
        i.id = m.getId();
        i.date = m.getDate().toString();
        i.type = m.getType().name();
        // Items must include self in the body (and also via RFC Link header).
        i.links = links.mapWithSelf(links.meal(uriInfo, m.getId()));
        return i;
    }

    private String buildMealsPageUrl(UriInfo uriInfo, String date, String mealType, int page, int size) {
        UriBuilder b = UriBuilder.fromUri(links.meals(uriInfo));
        if (date != null && !date.isBlank()) {
            b.queryParam("date", date);
        }
        if (mealType != null && !mealType.isBlank()) {
            b.queryParam("mealType", mealType);
        }
        b.queryParam("page", page);
        b.queryParam("size", size);
        return b.build().toString();
    }
}
