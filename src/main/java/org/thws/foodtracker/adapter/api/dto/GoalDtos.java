package org.thws.foodtracker.adapter.api.dto;

public final class GoalDtos {
    private GoalDtos() {}

    public static final class SetGoalRequest {
        public String date; // ISO yyyy-MM-dd
        public double caloriesGoal;
        public double proteinGoal;
        public double carbsGoal;
        public double fatGoal;
    }
}