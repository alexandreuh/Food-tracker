package org.thws.foodtracker.adapter.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Map;

public final class ApiEnvelope {
    private ApiEnvelope() {}

    public static final class Envelope<T> {
        public T data;

        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        public Map<String, String> links;

        public Envelope() {}

        public Envelope(T data, Map<String, String> links) {
            this.data = data;
            this.links = links;
        }
    }

    public static final class CollectionEnvelope<T> {
        public List<T> data;

        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        public Map<String, String> links;

        public CollectionEnvelope() {}

        public CollectionEnvelope(List<T> data, Map<String, String> links) {
            this.data = data;
            this.links = links;
        }
    }

    public static final class ErrorResponse {
        public String message;

        public ErrorResponse() {}

        public ErrorResponse(String message) {
            this.message = message;
        }
    }
}
