package org.thws.foodtracker.application.port.out;

import org.thws.foodtracker.domain.model.Meal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MealRepository {
    Meal save(Meal meal);
    Optional<Meal> findById(long id);
    List<Meal> findByDate(LocalDate date);

    /**
     * List meals with optional date filter and pagination.
     * If date is null, all meals are returned (paginated).
     * If type is null, meals of all types are returned.
     */
    List<Meal> list(LocalDate date, Meal.MealType type, int page, int size);
    void delete(long id);
    Meal update(long id, Meal meal);
}
