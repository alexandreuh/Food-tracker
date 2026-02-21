package org.thws.foodtracker.application.port.in;

import org.thws.foodtracker.domain.model.MealEntry;

import java.util.List;

public interface MealEntryUseCase {
    MealEntry add(long mealId, long foodId, double amountGrams);
    java.util.Optional<MealEntry> getById(long entryId);
    /**
     * List entries for a meal with pagination.
     */
    List<MealEntry> listForMeal(long mealId, int page, int size);
    void delete(long mealId, long entryId);

    void update(UpdateMealEntryCommand command);
    final class UpdateMealEntryCommand {
        public final long mealId;
        public final long entryId;
        public final Long foodId; // nullable means keep
        public final Double amountGrams; // nullable means keep

        public UpdateMealEntryCommand(long mealId, long entryId, Long foodId, Double amountGrams) {
            this.mealId = mealId;
            this.entryId = entryId;
            this.foodId = foodId;
            this.amountGrams = amountGrams;
        }
    }
}
