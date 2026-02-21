package org.thws.foodtracker.adapter.api.dto;

import java.util.Map;

public final class ReportDtos {
    private ReportDtos() {}

    public static final class DailyReportResponse {
        public String date;
        public double calories;
        public double protein;
        public double carbs;
        public double fat;
        public Double caloriesGoal;
        public Double proteinGoal;
        public Double carbsGoal;
        public Double fatGoal;
        public Map<String, String> links;
    }
}
