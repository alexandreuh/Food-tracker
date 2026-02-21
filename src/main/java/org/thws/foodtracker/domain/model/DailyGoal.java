package org.thws.foodtracker.domain.model;

import java.time.LocalDate;

public final class DailyGoal {
    private final LocalDate date;
    private final double targetCalories;
    private final double targetProtein;
    private final double targetCarbs;
    private final double targetFat;

    public DailyGoal(LocalDate date, double targetCalories, double targetProtein, double targetCarbs, double targetFat) {
        if (date == null) throw new IllegalArgumentException("Date must not be null");
        if (targetCalories < 0 || targetProtein < 0 || targetCarbs < 0 || targetFat < 0) {
            throw new IllegalArgumentException("Targets must not be negative");
        }
        this.date = date;
        this.targetCalories = targetCalories;
        this.targetProtein = targetProtein;
        this.targetCarbs = targetCarbs;
        this.targetFat = targetFat;
    }

    public LocalDate getDate() { return date; }
    public double getTargetCalories() { return targetCalories; }
    public double getTargetProtein() { return targetProtein; }
    public double getTargetCarbs() { return targetCarbs; }
    public double getTargetFat() { return targetFat; }
}
