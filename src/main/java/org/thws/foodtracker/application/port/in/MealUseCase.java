package org.thws.foodtracker.application.port.in;

import org.thws.foodtracker.domain.model.Meal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MealUseCase {
    Meal create(LocalDate date, Meal.MealType type);
    Optional<Meal> getById(long id);
    /**
     * List meals with optional date filter and pagination.
     * If date is null, all meals are returned (paginated).
     */
    List<Meal> list(LocalDate date, Meal.MealType type, int page, int size);
    void delete(long id);

    void update(UpdateMealCommand command);
    final class UpdateMealCommand {
        public final long id;
        public final String date; // yyyy-MM-dd, nullable means keep
        public final String type; // enum name, nullable means keep

        public UpdateMealCommand(long id, String date, String type) {
            this.id = id;
            this.date = date;
            this.type = type;
        }
    }
}
