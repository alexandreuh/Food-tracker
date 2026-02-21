package org.thws.foodtracker.adapter.api.dto;

import java.util.Map;

public final class FoodDtos {
    private FoodDtos() {}

    public static final class CreateFoodRequest {
        public String name;
        public double caloriesPer100g;
        public double proteinPer100g;
        public double carbsPer100g;
        public double fatPer100g;
    }

    public static final class FoodResponse {
        public Long id;
        public String name;
        public double caloriesPer100g;
        public double proteinPer100g;
        public double carbsPer100g;
        public double fatPer100g;
        public Map<String, String> links;
    }

    public static final class ErrorResponse {
        public String message;
        public ErrorResponse() {}
        public ErrorResponse(String message) { this.message = message; }
    }
}