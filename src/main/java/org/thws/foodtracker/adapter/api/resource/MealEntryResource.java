package org.thws.foodtracker.adapter.api.resource;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import jakarta.ws.rs.core.EntityTag;
import org.thws.foodtracker.adapter.api.caching.ETagService;
import org.thws.foodtracker.adapter.api.dto.ApiEnvelope;
import org.thws.foodtracker.adapter.api.hypermedia.LinkBuilder;
import org.thws.foodtracker.application.port.in.MealEntryUseCase;
import org.thws.foodtracker.domain.model.MealEntry;

import java.net.URI;
import java.util.List;

@Path("/demo/api/meals/{mealId}/entries")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MealEntryResource {

    @Inject MealEntryUseCase entryUseCase;
    @Inject
    LinkBuilder links;

    @Inject
    ETagService etagService;

    public static final class AddEntryRequest {
        @NotNull
        @Positive
        public Long foodId;

        @NotNull
        @Positive
        public Double amountGrams;
    }

    public static final class UpdateMealEntryRequest {
        public Long foodId; // nullable
        public Double amountGrams; // nullable
    }

    public static final class EntryItem {
        public Long id;
        public long mealId;
        public long foodId;
        public String foodName;
        public double amountGrams;
        public double calories;
        public double protein;
        public double carbs;
        public double fat;
        public java.util.Map<String, String> links;
    }

    @POST
    public Response add(@PathParam("mealId") long mealId,
                        @Valid AddEntryRequest req,
                        @Context UriInfo uriInfo) {

        var created = entryUseCase.add(mealId, req.foodId, req.amountGrams);

        String entryUrl = links.mealEntry(uriInfo, mealId, created.getId());
        String entriesUrl = links.mealEntries(uriInfo, mealId);
        String mealUrl = links.meal(uriInfo, mealId);

        URI location = URI.create(entryUrl);
        return Response.created(location)
                .header(HttpHeaders.LINK, links.linkHeader(entriesUrl, "getAllEntries"))
                .header(HttpHeaders.LINK, links.linkHeader(entriesUrl, "createEntry"))
                .header(HttpHeaders.LINK, links.linkHeader(entryUrl, "getEntry"))
                            .header(HttpHeaders.LINK, links.linkHeader(entryUrl, "updateEntry"))
                .header(HttpHeaders.LINK, links.linkHeader(entryUrl, "deleteEntry"))
                .header(HttpHeaders.LINK, links.linkHeader(mealUrl, "getMeal"))
                .build();
    }

    @GET
    public Response list(@PathParam("mealId") long mealId,
                         @QueryParam("page") @DefaultValue("0") int page,
                         @QueryParam("size") @DefaultValue("50") int size,
                         @HeaderParam("If-None-Match") String ifNoneMatch,
                         @Context UriInfo uriInfo) {
        if (page < 0) page = 0;
        if (size <= 0 || size > 200) size = 50;

        List<MealEntry> entriesPlusOne = entryUseCase.listForMeal(mealId, page, size + 1);
        boolean hasNext = entriesPlusOne.size() > size;
        List<MealEntry> entries = hasNext ? entriesPlusOne.subList(0, size) : entriesPlusOne;

        var items = entries.stream().map(e -> toItem(e, uriInfo)).toList();

        // Collection itself has no links in the body.
        var env = new ApiEnvelope.CollectionEnvelope<>(items, null);

        String entriesUrl = links.mealEntries(uriInfo, mealId);
        String templateUrl = links.mealEntriesTemplate(uriInfo, mealId);
        String mealUrl = links.meal(uriInfo, mealId);
        String selfUrl = uriInfo.getRequestUri().toString();
        EntityTag tag = etagService.tagFor(env);
        boolean notModified = etagService.matchesIfNoneMatch(ifNoneMatch, tag);
        Response.ResponseBuilder rb = (notModified ? Response.notModified() : Response.ok(env))
                .tag(tag)
                .header("Cache-Control", "private, max-age=30")
                .header(HttpHeaders.LINK, links.linkHeader(selfUrl, "self"))
                .header(HttpHeaders.LINK, links.linkHeader(entriesUrl, "getAllEntries"))
                .header(HttpHeaders.LINK, links.linkHeader(entriesUrl, "createEntry"))
                .header(HttpHeaders.LINK, links.linkHeader(templateUrl, "getAllEntriesTemplate"))
                .header(HttpHeaders.LINK, links.linkHeader(mealUrl, "getMeal"))
                ;

        if (page > 0) {
            rb.header(HttpHeaders.LINK, links.linkHeader(buildEntriesPageUrl(uriInfo, mealId, page - 1, size), "prev"));
        }
        if (hasNext) {
            rb.header(HttpHeaders.LINK, links.linkHeader(buildEntriesPageUrl(uriInfo, mealId, page + 1, size), "next"));
        }
        return rb.build();
    }

    @GET
    @Path("/{entryId}")
    public Response get(@PathParam("mealId") long mealId,
                        @PathParam("entryId") long entryId,
                        @HeaderParam("If-None-Match") String ifNoneMatch,
                        @Context UriInfo uriInfo) {
        return entryUseCase.getById(entryId)
                .filter(e -> e.getMealId() == mealId)
                .map(e -> {
                    String entryUrl = links.mealEntry(uriInfo, mealId, entryId);
                    String entriesUrl = links.mealEntries(uriInfo, mealId);
                    String mealUrl = links.meal(uriInfo, mealId);
                    var env = new ApiEnvelope.Envelope<>(toItem(e, uriInfo), null);
                    EntityTag tag = etagService.tagFor(env);
                    boolean notModified = etagService.matchesIfNoneMatch(ifNoneMatch, tag);
                    return (notModified ? Response.notModified() : Response.ok(env))
                            .tag(tag)
                            .header("Cache-Control", "private, max-age=60")
                            .header(HttpHeaders.LINK, links.linkHeader(entryUrl, "self"))
                            .header(HttpHeaders.LINK, links.linkHeader(entriesUrl, "getAllEntries"))
                            .header(HttpHeaders.LINK, links.linkHeader(entriesUrl, "createEntry"))
                            .header(HttpHeaders.LINK, links.linkHeader(entryUrl, "getEntry"))
                            .header(HttpHeaders.LINK, links.linkHeader(entryUrl, "updateEntry"))
                            .header(HttpHeaders.LINK, links.linkHeader(entryUrl, "deleteEntry"))
                            .header(HttpHeaders.LINK, links.linkHeader(mealUrl, "getMeal"))
                            .build();
                })
                .orElseGet(() -> Response.status(Response.Status.NOT_FOUND)
                        .entity(new ApiEnvelope.ErrorResponse("Entry not found"))
                        .build());
    }

    
    @PUT
    @Path("/{entryId}")
    public Response update(@PathParam("mealId") long mealId,
                           @PathParam("entryId") long entryId,
                           @HeaderParam("If-Match") String ifMatch,
                           UpdateMealEntryRequest request,
                           @Context UriInfo uriInfo) {

        // Unit25: prevent lost updates via conditional PUT (If-Match).
        var currentOpt = entryUseCase.getById(entryId);
        if (currentOpt.isEmpty()) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ApiEnvelope.ErrorResponse("Entry not found"))
                    .build();
        }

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

        entryUseCase.update(new MealEntryUseCase.UpdateMealEntryCommand(mealId, entryId, request.foodId, request.amountGrams));

        String self = links.mealEntry(uriInfo, mealId, entryId);
        Response.ResponseBuilder rb = Response.noContent();
        rb.header(HttpHeaders.LINK, links.linkHeader(self, "self"));
        rb.header(HttpHeaders.LINK, links.linkHeader(self, "getEntry"));
        rb.header(HttpHeaders.LINK, links.linkHeader(self, "updateEntry"));
        rb.header(HttpHeaders.LINK, links.linkHeader(self, "deleteEntry"));
        rb.header(HttpHeaders.LINK, links.linkHeader(links.mealEntries(uriInfo, mealId), "getAllEntries"));
        return rb.build();
    }

    @DELETE
    @Path("/{entryId}")
    public Response delete(@PathParam("mealId") long mealId, @PathParam("entryId") long entryId, @Context UriInfo uriInfo) {
        entryUseCase.delete(mealId, entryId);

        // 204: keine Body-Links. Optional Link Header zurück zur collection.
        String selfUrl = uriInfo.getRequestUri().toString();
        String collection = links.mealEntries(uriInfo, mealId);
        return Response.noContent()
                .header(HttpHeaders.LINK, links.linkHeader(selfUrl, "self"))
                .header(HttpHeaders.LINK, links.linkHeader(collection, "getAllEntries"))
                .header(HttpHeaders.LINK, links.linkHeader(collection, "createEntry"))
                .header(HttpHeaders.LINK, links.linkHeader(links.meal(uriInfo, mealId), "getMeal"))
                .build();
    }

    private EntryItem toItem(MealEntry e, UriInfo uriInfo) {
        EntryItem i = new EntryItem();
        i.id = e.getId();
        i.mealId = e.getMealId();
        i.foodId = e.getFood().getId();
        i.foodName = e.getFood().getName();
        i.amountGrams = e.getAmountGrams();
        i.calories = e.getCalories();
        i.protein = e.getProtein();
        i.carbs = e.getCarbs();
        i.fat = e.getFat();
        // Items must include self in the body (and also via RFC Link header).
        i.links = links.mapWithSelf(links.mealEntry(uriInfo, e.getMealId(), e.getId()));
        return i;
    }

    private String buildEntriesPageUrl(UriInfo uriInfo, long mealId, int page, int size) {
        UriBuilder b = UriBuilder.fromUri(links.mealEntries(uriInfo, mealId));
        b.queryParam("page", page);
        b.queryParam("size", size);
        return b.build().toString();
    }
}

