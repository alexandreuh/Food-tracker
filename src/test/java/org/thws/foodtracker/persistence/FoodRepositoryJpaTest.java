package org.thws.foodtracker.persistence;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.thws.foodtracker.application.port.out.FoodRepository;
import org.thws.foodtracker.domain.model.Food;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Persistence-focused tests for the JPA adapter.
 * These tests start Quarkus and use the real EntityManager/H2 database.
 */
@QuarkusTest
public class FoodRepositoryJpaTest {

    @Inject
    FoodRepository foodRepo;

    @Test
    @TestTransaction
    void save_and_findById_roundtrip() {
        Food created = foodRepo.save(new Food(null, "Apple", 52, 0.3, 14, 0.2));
        assertNotNull(created.getId());

        Food loaded = foodRepo.findById(created.getId()).orElseThrow();
        assertEquals("Apple", loaded.getName());
        assertEquals(52, loaded.getCaloriesPer100g());
    }

    @Test
    @TestTransaction
    void list_with_filter_and_pagination_works() {
        foodRepo.save(new Food(null, "Apple", 52, 0.3, 14, 0.2));
        foodRepo.save(new Food(null, "Banana", 89, 1.1, 23, 0.3));
        foodRepo.save(new Food(null, "Pineapple", 50, 0.5, 13, 0.1));

        // filter contains "apple" -> Apple + Pineapple
        var filtered = foodRepo.list("apple", 0, 50);
        assertEquals(2, filtered.size());

        // pagination size 1 should return exactly one element per page
        var page0 = foodRepo.list(null, 0, 1);
        var page1 = foodRepo.list(null, 1, 1);
        assertEquals(1, page0.size());
        assertEquals(1, page1.size());
        assertNotEquals(page0.get(0).getId(), page1.get(0).getId());
    }
}
