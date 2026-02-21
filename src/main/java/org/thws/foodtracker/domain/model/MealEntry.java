package org.thws.foodtracker.domain.model;

public final class MealEntry {
    private final Long id;
    private final long mealId;
    private final Food food;
    private final double amountGrams;

    private final double calories;
    private final double protein;
    private final double carbs;
    private final double fat;

    public MealEntry(Long id, long mealId, Food food, double amountGrams) {
        if (mealId <= 0) throw new IllegalArgumentException("mealId must be > 0");
        if (food == null) throw new IllegalArgumentException("Food must not be null");
        if (amountGrams <= 0) throw new IllegalArgumentException("Amount must be > 0");

        this.id = id;
        this.mealId = mealId;
        this.food = food;
        this.amountGrams = amountGrams;

        double factor = amountGrams / 100.0;
        this.calories = food.getCaloriesPer100g() * factor;
        this.protein = food.getProteinPer100g() * factor;
        this.carbs = food.getCarbsPer100g() * factor;
        this.fat = food.getFatPer100g() * factor;
    }

    public Long getId() { return id; }
    public long getMealId() { return mealId; }
    public Food getFood() { return food; }
    public double getAmountGrams() { return amountGrams; }

    public double getCalories() { return calories; }
    public double getProtein() { return protein; }
    public double getCarbs() { return carbs; }
    public double getFat() { return fat; }

    public MealEntry withId(Long newId) { return new MealEntry(newId, mealId, food, amountGrams); }
}

