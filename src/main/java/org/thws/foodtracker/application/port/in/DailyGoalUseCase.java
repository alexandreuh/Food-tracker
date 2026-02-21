package org.thws.foodtracker.application.port.in;

import org.thws.foodtracker.domain.model.DailyGoal;

import java.time.LocalDate;
import java.util.Optional;

public interface DailyGoalUseCase {
    DailyGoal setOrUpdate(LocalDate date, double targetCalories, double targetProtein, double targetCarbs, double targetFat);
    Optional<DailyGoal> get(LocalDate date);
    /**
     * List goals with optional date range filtering and pagination.
     * If from/to are null, the range is unbounded.
     */
    java.util.List<DailyGoal> list(LocalDate from, LocalDate to, int page, int size);
    void delete(LocalDate date);
}