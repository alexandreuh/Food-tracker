package org.thws.foodtracker.domain.model;

import java.util.Objects;

public final class Food {
    private final Long id;
    private final String name;
    private final double caloriesPer100g;
    private final double proteinPer100g;
    private final double carbsPer100g;
    private final double fatPer100g;

    public Food(Long id, String name,
                double caloriesPer100g,
                double proteinPer100g,
                double carbsPer100g,
                double fatPer100g) {

        if (name == null || name.isBlank()) throw new IllegalArgumentException("Food name must not be empty");
        if (caloriesPer100g < 0 || proteinPer100g < 0 || carbsPer100g < 0 || fatPer100g < 0) {
            throw new IllegalArgumentException("Nutritional values must not be negative");
        }

        this.id = id;
        this.name = name;
        this.caloriesPer100g = caloriesPer100g;
        this.proteinPer100g = proteinPer100g;
        this.carbsPer100g = carbsPer100g;
        this.fatPer100g = fatPer100g;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public double getCaloriesPer100g() { return caloriesPer100g; }
    public double getProteinPer100g() { return proteinPer100g; }
    public double getCarbsPer100g() { return carbsPer100g; }
    public double getFatPer100g() { return fatPer100g; }

    public Food withId(Long newId) {
        return new Food(newId, name, caloriesPer100g, proteinPer100g, carbsPer100g, fatPer100g);
    }

    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Food other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override public int hashCode() { return Objects.hash(id); }
}