package org.thws.foodtracker.application.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.thws.foodtracker.application.port.in.DailyReportUseCase;
import org.thws.foodtracker.application.port.out.DailyGoalRepository;
import org.thws.foodtracker.application.port.out.MealEntryRepository;
import org.thws.foodtracker.application.port.out.MealRepository;
import org.thws.foodtracker.domain.model.Meal;
import org.thws.foodtracker.domain.model.MealEntry;

import java.time.LocalDate;
import java.util.List;

@ApplicationScoped
public class DailyReportService implements DailyReportUseCase {

    private final MealRepository mealRepo;
    private final MealEntryRepository entryRepo;
    private final DailyGoalRepository goalRepo;

    @Inject
    public DailyReportService(MealRepository mealRepo, MealEntryRepository entryRepo, DailyGoalRepository goalRepo) {
        this.mealRepo = mealRepo;
        this.entryRepo = entryRepo;
        this.goalRepo = goalRepo;
    }

    @Override
    public DailySummary view(LocalDate date) {
        if (date == null) throw new IllegalArgumentException("date must not be null");

        List<Meal> meals = mealRepo.findByDate(date);

        double calories = 0, protein = 0, carbs = 0, fat = 0;

        // Use repository pagination to avoid loading arbitrarily large result sets.
        final int size = 200;
        for (Meal meal : meals) {
            int page = 0;
            while (true) {
                List<MealEntry> entries = entryRepo.findByMealId(meal.getId(), page, size);
                for (MealEntry e : entries) {
                    calories += e.getCalories();
                    protein += e.getProtein();
                    carbs += e.getCarbs();
                    fat += e.getFat();
                }

                if (entries.size() < size) {
                    break;
                }
                page++;
            }
        }

        var goalOpt = goalRepo.findByDate(date);

        return new DailySummary(
                date, calories, protein, carbs, fat,
                goalOpt.map(g -> g.getTargetCalories()).orElse(null),
                goalOpt.map(g -> g.getTargetProtein()).orElse(null),
                goalOpt.map(g -> g.getTargetCarbs()).orElse(null),
                goalOpt.map(g -> g.getTargetFat()).orElse(null)
        );
    }
}
