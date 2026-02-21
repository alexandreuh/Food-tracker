package org.thws.foodtracker.domain;

import org.junit.jupiter.api.Test;
import org.thws.foodtracker.domain.model.Food;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pure unit tests for core domain rules (no Quarkus, no database).
 */
public class FoodDomainTest {

    @Test
    void constructor_rejects_blank_name() {
        assertThrows(IllegalArgumentException.class,
                () -> new Food(null, "   ", 10, 1, 1, 1));
    }

    @Test
    void constructor_rejects_negative_values() {
        assertThrows(IllegalArgumentException.class,
                () -> new Food(null, "Apple", -1, 0, 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Food(null, "Apple", 0, -1, 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Food(null, "Apple", 0, 0, -1, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Food(null, "Apple", 0, 0, 0, -1));
    }

    @Test
    void withId_copies_values_and_sets_id() {
        Food f = new Food(null, "Apple", 52, 0.3, 14, 0.2);
        Food withId = f.withId(42L);
        assertEquals(42L, withId.getId());
        assertEquals("Apple", withId.getName());
        assertEquals(52, withId.getCaloriesPer100g());
    }
}
