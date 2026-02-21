package org.thws.foodtracker.adapter.api.error;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.thws.foodtracker.adapter.api.dto.ApiEnvelope;

/**
 * Maps common domain/use-case argument errors to proper HTTP status codes.
 *
 * We intentionally throw {@link IllegalArgumentException} in the application layer
 * for invalid input and "not found" situations (e.g., unknown ids).
 * Without a mapper, those exceptions bubble up as 500 errors.
 */
@Provider
public class IllegalArgumentExceptionMapper implements ExceptionMapper<IllegalArgumentException> {

    @Override
    public Response toResponse(IllegalArgumentException exception) {
        String msg = exception.getMessage();
        if (msg == null || msg.isBlank()) msg = "Invalid request";

        // Heuristic mapping:
        // - "not found" => 404
        // - everything else => 400
        int status = msg.toLowerCase().contains("not found")
                ? Response.Status.NOT_FOUND.getStatusCode()
                : Response.Status.BAD_REQUEST.getStatusCode();

        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ApiEnvelope.ErrorResponse(msg))
                .build();
    }
}
