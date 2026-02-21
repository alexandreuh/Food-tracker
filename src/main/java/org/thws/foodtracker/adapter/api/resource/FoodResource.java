package org.thws.foodtracker.adapter.api.resource;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import jakarta.ws.rs.core.EntityTag;
import org.thws.foodtracker.adapter.api.caching.ETagService;
import org.thws.foodtracker.adapter.api.dto.ApiEnvelope;
import org.thws.foodtracker.adapter.api.hypermedia.LinkBuilder;
import org.thws.foodtracker.application.port.in.FoodUseCase;
import org.thws.foodtracker.domain.model.Food;

import java.net.URI;
import java.util.List;

@Path("/demo/api/foods")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class FoodResource {

    @Inject FoodUseCase foodUseCase;
    @Inject
    LinkBuilder links;

    @Inject
    ETagService etagService;

    public static final class CreateFoodRequest {
        @NotBlank
        public String name;

        /**
         * Use wrapper types + Bean Validation so missing JSON fields do NOT silently default to 0.
         */
        @NotNull
        @PositiveOrZero
        public Double caloriesPer100g;

        @NotNull
        @PositiveOrZero
        public Double proteinPer100g;

        @NotNull
        @PositiveOrZero
        public Double carbsPer100g;

        @NotNull
        @PositiveOrZero
        public Double fatPer100g;
    }

    public static final class UpdateFoodRequest {
        @NotBlank
        public String name;

        @NotNull
        @PositiveOrZero
        public Double caloriesPer100g;

        @NotNull
        @PositiveOrZero
        public Double proteinPer100g;

        @NotNull
        @PositiveOrZero
        public Double carbsPer100g;

        @NotNull
        @PositiveOrZero
        public Double fatPer100g;
    }

    public static final class FoodItem {
        public Long id;
        public String name;
        public double caloriesPer100g;
        public double proteinPer100g;
        public double carbsPer100g;
        public double fatPer100g;
        public java.util.Map<String, String> links;
    }

    @POST
    public Response create(@Valid CreateFoodRequest request, @Context UriInfo uriInfo) {

        var cmd = new FoodUseCase.CreateFoodCommand(
                request.name,
                request.caloriesPer100g,
                request.proteinPer100g,
                request.carbsPer100g,
                request.fatPer100g
        );

        var created = foodUseCase.create(cmd);

        String foodUrl = links.food(uriInfo, created.getId());
        String foodsUrl = links.foods(uriInfo);

        URI location = URI.create(foodUrl);
        return Response.created(location)
                .header(HttpHeaders.LINK, links.linkHeader(foodUrl, "self"))
                .header(HttpHeaders.LINK, links.linkHeader(foodsUrl, "getAllFoods"))
                .header(HttpHeaders.LINK, links.linkHeader(foodsUrl, "createFood"))
                .header(HttpHeaders.LINK, links.linkHeader(foodUrl, "updateFood"))
                .build();
    }

    @GET
    public Response list(@QueryParam("name") String name,
                         @QueryParam("page") @DefaultValue("0") int page,
                         @QueryParam("size") @DefaultValue("50") int size,
                         @HeaderParam("If-None-Match") String ifNoneMatch,
                         @Context UriInfo uriInfo) {
        if (page < 0) page = 0;
        if (size <= 0 || size > 200) size = 50;

        // Fetch one extra element to know whether there is a next page.
        List<Food> foodsPlusOne = foodUseCase.list(name, page, size + 1);
        boolean hasNext = foodsPlusOne.size() > size;
        List<Food> foods = hasNext ? foodsPlusOne.subList(0, size) : foodsPlusOne;

        var items = foods.stream()
                .map(f -> toItem(f, uriInfo))
                .toList();

        String foodsUrl = links.foods(uriInfo);
        String templateUrl = links.foodsTemplate(uriInfo);

        String selfUrl = uriInfo.getRequestUri().toString();

        // Collection body: only "data" (no links map at all).
        var entity = new ApiEnvelope.CollectionEnvelope<>(items, null);
        EntityTag tag = etagService.tagFor(entity);
        boolean notModified = etagService.matchesIfNoneMatch(ifNoneMatch, tag);

        Response.ResponseBuilder rb = (notModified ? Response.notModified() : Response.ok(entity))
                .tag(tag)
                .header("Cache-Control", "private, max-age=30")
                .header(HttpHeaders.LINK, links.linkHeader(selfUrl, "self"))
                .header(HttpHeaders.LINK, links.linkHeader(foodsUrl, "getAllFoods"))
                .header(HttpHeaders.LINK, links.linkHeader(foodsUrl, "createFood"))
                // Template for filter + pagination options (RFC6570-style)
                .header(HttpHeaders.LINK, links.linkHeader(templateUrl, "getAllFoodsTemplate"));

        // Pagination links: prev / next only if they really exist
        if (page > 0) {
            String prevUrl = buildFoodsPageUrl(uriInfo, name, page - 1, size);
            rb.header(HttpHeaders.LINK, links.linkHeader(prevUrl, "prev"));
        }
        if (hasNext) {
            String nextUrl = buildFoodsPageUrl(uriInfo, name, page + 1, size);
            rb.header(HttpHeaders.LINK, links.linkHeader(nextUrl, "next"));
        }
        return rb.build();
    }

    @GET
    @Path("/{id}")
    public Response get(@PathParam("id") long id,
                        @HeaderParam("If-None-Match") String ifNoneMatch,
                        @Context UriInfo uriInfo) {
        return foodUseCase.getById(id)
                .map(f -> {
                    String foodsUrl = links.foods(uriInfo);
                    String foodUrl = links.food(uriInfo, id);
                    var env = new ApiEnvelope.Envelope<>(toItem(f, uriInfo), null);
                    EntityTag tag = etagService.tagFor(env);
                    boolean notModified = etagService.matchesIfNoneMatch(ifNoneMatch, tag);
                    return (notModified ? Response.notModified() : Response.ok(env))
                            .tag(tag)
                            .header("Cache-Control", "private, max-age=60")
                            .header(HttpHeaders.LINK, links.linkHeader(foodUrl, "self"))
                            .header(HttpHeaders.LINK, links.linkHeader(foodsUrl, "getAllFoods"))
                            .header(HttpHeaders.LINK, links.linkHeader(foodsUrl, "createFood"))
                            .header(HttpHeaders.LINK, links.linkHeader(foodUrl, "getFood"))
                            // required so clients can discover PUT via hypermedia
                            .header(HttpHeaders.LINK, links.linkHeader(foodUrl, "updateFood"))
                            .header(HttpHeaders.LINK, links.linkHeader(foodUrl, "deleteFood"))
                            .build();
                })
                .orElseGet(() -> Response.status(Response.Status.NOT_FOUND)
                        .entity(new ApiEnvelope.ErrorResponse("Food not found: " + id))
                        .build());
    }

    
    @PUT
    @Path("/{id}")
    public Response update(@PathParam("id") long id,
                           @HeaderParam("If-Match") String ifMatch,
                           @Valid UpdateFoodRequest request,
                           @Context UriInfo uriInfo) {

        // Unit25: prevent lost updates via conditional PUT (If-Match).
        // Client must send the ETag they last observed.
        var currentOpt = foodUseCase.getById(id);
        if (currentOpt.isEmpty()) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ApiEnvelope.ErrorResponse("Food not found: " + id))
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
        foodUseCase.update(new FoodUseCase.UpdateFoodCommand(
                id,
                request.name,
                request.caloriesPer100g,
                request.proteinPer100g,
                request.carbsPer100g,
                request.fatPer100g
        ));

        // 204 No Content, navigation via Link headers
        String self = links.food(uriInfo, id);
        Response.ResponseBuilder rb = Response.noContent();
        rb.header(HttpHeaders.LINK, links.linkHeader(self, "self"));
        rb.header(HttpHeaders.LINK, links.linkHeader(self, "getFood"));
        rb.header(HttpHeaders.LINK, links.linkHeader(self, "updateFood"));
        rb.header(HttpHeaders.LINK, links.linkHeader(self, "deleteFood"));
        rb.header(HttpHeaders.LINK, links.linkHeader(links.foods(uriInfo), "getAllFoods"));
        return rb.build();
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") long id, @Context UriInfo uriInfo) {
        // 204 No Content wie gefordert
        foodUseCase.delete(id);

        // Optional aber hilfreich: Link Header für Navigation trotz 204
        String foodsUrl = links.foods(uriInfo);
        String rootUrl = links.root(uriInfo);

        String selfUrl = uriInfo.getRequestUri().toString();

        return Response.noContent()
                .header(HttpHeaders.LINK, links.linkHeader(selfUrl, "self"))
                .header(HttpHeaders.LINK, links.linkHeader(foodsUrl, "getAllFoods"))
                .header(HttpHeaders.LINK, links.linkHeader(foodsUrl, "createFood"))
                .header(HttpHeaders.LINK, links.linkHeader(rootUrl, "root"))
                .build();
    }

    private FoodItem toItem(Food f, UriInfo uriInfo) {
        FoodItem i = new FoodItem();
        i.id = f.getId();
        i.name = f.getName();
        i.caloriesPer100g = f.getCaloriesPer100g();
        i.proteinPer100g = f.getProteinPer100g();
        i.carbsPer100g = f.getCarbsPer100g();
        i.fatPer100g = f.getFatPer100g();
        // Items must include self in the body (and also via RFC Link header).
        i.links = links.mapWithSelf(links.food(uriInfo, f.getId()));
        return i;
    }

    private String buildFoodsPageUrl(UriInfo uriInfo, String name, int page, int size) {
        UriBuilder b = UriBuilder.fromUri(links.foods(uriInfo));
        if (name != null && !name.isBlank()) {
            b.queryParam("name", name.trim());
        }
        b.queryParam("page", page);
        b.queryParam("size", size);
        return b.build().toString();
    }
}
