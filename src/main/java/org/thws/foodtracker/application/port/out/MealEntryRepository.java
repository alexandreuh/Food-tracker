package org.thws.foodtracker.application.port.out;

import org.thws.foodtracker.domain.model.MealEntry;

import java.util.List;
import java.util.Optional;

public interface MealEntryRepository {
    MealEntry save(MealEntry entry);
    Optional<MealEntry> findById(long id);
    List<MealEntry> findByMealId(long mealId, int page, int size);

    /**
     * Convenience overload for internal use-cases that need all entries of a meal.
     * Note: API endpoints should use the paginated variant.
     */
    default List<MealEntry> findByMealId(long mealId) {
        // Fetch a large first page. Reports that need "all" entries should
        // prefer iterating pages explicitly, but this keeps existing code compiling.
        return findByMealId(mealId, 0, Integer.MAX_VALUE);
    }
    void delete(long id);
    MealEntry update(long id, Long foodId, Double amountGrams);

    /**
     * Used to guard deletes of Foods that are referenced by existing meal entries.
     */
    boolean existsByFoodId(long foodId);
}
