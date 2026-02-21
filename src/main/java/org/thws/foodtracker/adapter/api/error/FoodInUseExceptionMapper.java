package org.thws.foodtracker.adapter.api.error;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.thws.foodtracker.adapter.api.dto.ApiEnvelope;
import org.thws.foodtracker.application.service.FoodService;

/**
 * Maps "Food still referenced" situations to HTTP 409 (Conflict).
 *
 * We intentionally use a dedicated exception here to avoid relying on database
 * constraint error strings, and to keep the API behavior deterministic.
 */
@Provider
public class FoodInUseExceptionMapper implements ExceptionMapper<FoodService.FoodInUseException> {

    @Override
    public Response toResponse(FoodService.FoodInUseException exception) {
        String msg = exception.getMessage();
        if (msg == null || msg.isBlank()) msg = "Food is in use";

        return Response.status(Response.Status.CONFLICT)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ApiEnvelope.ErrorResponse(msg))
                .build();
    }
}
