package org.thws.foodtracker.application.port.out;

import org.thws.foodtracker.domain.model.DailyGoal;

import java.time.LocalDate;
import java.util.Optional;

public interface DailyGoalRepository {
    DailyGoal save(DailyGoal goal);
    Optional<DailyGoal> findByDate(LocalDate date);
    java.util.List<DailyGoal> list(LocalDate from, LocalDate to, int page, int size);
    void deleteByDate(LocalDate date);
}
