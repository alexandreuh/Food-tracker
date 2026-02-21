package org.thws.foodtracker.domain.model;

import java.time.LocalDate;

public final class Meal {
    public enum MealType { BREAKFAST, LUNCH, DINNER, SNACK }

    private final Long id;
    private final LocalDate date;
    private final MealType type;

    public Meal(Long id, LocalDate date, MealType type) {
        if (date == null) throw new IllegalArgumentException("Meal date must not be null");
        if (type == null) throw new IllegalArgumentException("Meal type must not be null");
        this.id = id;
        this.date = date;
        this.type = type;
    }

    public Long getId() { return id; }
    public LocalDate getDate() { return date; }
    public MealType getType() { return type; }

    public Meal withId(Long newId) { return new Meal(newId, date, type); }
}
