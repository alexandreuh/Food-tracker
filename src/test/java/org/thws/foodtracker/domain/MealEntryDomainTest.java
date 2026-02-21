package org.thws.foodtracker.domain;

import org.junit.jupiter.api.Test;
import org.thws.foodtracker.domain.model.Food;
import org.thws.foodtracker.domain.model.MealEntry;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pure unit tests for MealEntry computation rules.
 */
public class MealEntryDomainTest {

    @Test
    void calories_and_macros_are_scaled_by_amount() {
        Food food = new Food(null, "Rice", 200, 4, 44, 1);
        MealEntry entry = new MealEntry(null, 10L, food, 150.0);

        // factor 1.5
        assertEquals(300.0, entry.getCalories(), 0.0001);
        assertEquals(6.0, entry.getProtein(), 0.0001);
        assertEquals(66.0, entry.getCarbs(), 0.0001);
        assertEquals(1.5, entry.getFat(), 0.0001);
    }

    @Test
    void constructor_rejects_invalid_inputs() {
        Food food = new Food(null, "Rice", 200, 4, 44, 1);
        assertThrows(IllegalArgumentException.class, () -> new MealEntry(null, 0L, food, 100));
        assertThrows(IllegalArgumentException.class, () -> new MealEntry(null, 1L, null, 100));
        assertThrows(IllegalArgumentException.class, () -> new MealEntry(null, 1L, food, 0));
    }
}
