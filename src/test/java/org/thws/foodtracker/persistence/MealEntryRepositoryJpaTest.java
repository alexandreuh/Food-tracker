package org.thws.foodtracker.persistence;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.thws.foodtracker.application.port.out.FoodRepository;
import org.thws.foodtracker.application.port.out.MealEntryRepository;
import org.thws.foodtracker.application.port.out.MealRepository;
import org.thws.foodtracker.domain.model.Food;
import org.thws.foodtracker.domain.model.Meal;
import org.thws.foodtracker.domain.model.MealEntry;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
public class MealEntryRepositoryJpaTest {

    @Inject MealRepository mealRepo;
    @Inject FoodRepository foodRepo;
    @Inject MealEntryRepository entryRepo;

    @Test
    @TestTransaction
    void findByMealId_pagination_returns_expected_entries() {
        Meal meal = mealRepo.save(new Meal(null, LocalDate.now(), Meal.MealType.BREAKFAST));
        Food food = foodRepo.save(new Food(null, "Oats", 389, 17, 66, 7));

        entryRepo.save(new MealEntry(null, meal.getId(), food, 50));
        entryRepo.save(new MealEntry(null, meal.getId(), food, 60));

        var page0 = entryRepo.findByMealId(meal.getId(), 0, 1);
        var page1 = entryRepo.findByMealId(meal.getId(), 1, 1);

        assertEquals(1, page0.size());
        assertEquals(1, page1.size());
        assertNotEquals(page0.get(0).getId(), page1.get(0).getId());
    }
}
