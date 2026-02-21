package org.thws.foodtracker.adapter.api.dto;

public final class MealDtos {
    private MealDtos() {}

    public static final class CreateMealRequest {
        public String date;     // ISO yyyy-MM-dd
        public String type;     // BREAKFAST/LUNCH/DINNER/SNACK
    }
}
