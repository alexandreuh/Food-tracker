package org.thws.foodtracker.application.port.in;

import java.time.LocalDate;

public interface DailyReportUseCase {
    DailySummary view(LocalDate date);

    final class DailySummary {
        public final LocalDate date;
        public final double calories;
        public final double protein;
        public final double carbs;
        public final double fat;
        public final Double targetCalories;
        public final Double targetProtein;
        public final Double targetCarbs;
        public final Double targetFat;

        public DailySummary(LocalDate date, double calories, double protein, double carbs, double fat,
                            Double targetCalories, Double targetProtein, Double targetCarbs, Double targetFat) {
            this.date = date;
            this.calories = calories;
            this.protein = protein;
            this.carbs = carbs;
            this.fat = fat;
            this.targetCalories = targetCalories;
            this.targetProtein = targetProtein;
            this.targetCarbs = targetCarbs;
            this.targetFat = targetFat;
        }
    }
}
