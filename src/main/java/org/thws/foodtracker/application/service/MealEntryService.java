package org.thws.foodtracker.application.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import io.quarkus.cache.Cache;
import io.quarkus.cache.CacheManager;
import org.thws.foodtracker.application.port.in.MealEntryUseCase;
import org.thws.foodtracker.application.port.out.FoodRepository;
import org.thws.foodtracker.application.port.out.MealEntryRepository;
import org.thws.foodtracker.application.port.out.MealRepository;
import org.thws.foodtracker.domain.model.Food;
import org.thws.foodtracker.domain.model.MealEntry;

import java.util.Optional;
import java.util.List;

@ApplicationScoped
public class MealEntryService implements MealEntryUseCase {

    private final MealRepository mealRepo;
    private final FoodRepository foodRepo;
    private final MealEntryRepository entryRepo;
    private final CacheManager cacheManager;

    @Inject
    public MealEntryService(MealRepository mealRepo, FoodRepository foodRepo, MealEntryRepository entryRepo, CacheManager cacheManager) {
        this.mealRepo = mealRepo;
        this.foodRepo = foodRepo;
        this.entryRepo = entryRepo;
        this.cacheManager = cacheManager;
    }

    private Cache dailyReportCache() {
        return cacheManager.getCache("daily-report").orElseThrow();
    }

    @Override
    @Transactional
    public MealEntry add(long mealId, long foodId, double amountGrams) {
        if (mealId <= 0) throw new IllegalArgumentException("mealId must be > 0");
        if (foodId <= 0) throw new IllegalArgumentException("foodId must be > 0");
        if (amountGrams <= 0) throw new IllegalArgumentException("amountGrams must be > 0");

        mealRepo.findById(mealId).orElseThrow(() -> new IllegalArgumentException("Meal not found: " + mealId));
        Food food = foodRepo.findById(foodId).orElseThrow(() -> new IllegalArgumentException("Food not found: " + foodId));

        MealEntry created = entryRepo.save(new MealEntry(null, mealId, food, amountGrams));
        // Meal entries influence daily report calculations -> invalidate cache.
        dailyReportCache().invalidateAll().await().indefinitely();
        return created;
    }

    @Override
    public Optional<MealEntry> getById(long entryId) {
        if (entryId <= 0) throw new IllegalArgumentException("entryId must be > 0");
        return entryRepo.findById(entryId);
    }

    @Override
    public List<MealEntry> listForMeal(long mealId, int page, int size) {
        if (mealId <= 0) throw new IllegalArgumentException("mealId must be > 0");
        if (page < 0) page = 0;
        if (size <= 0) size = 50;

        // If the parent resource does not exist, the nested collection must not silently
        // return an empty list. This endpoint is a subresource of /meals/{mealId}.
        mealRepo.findById(mealId)
                .orElseThrow(() -> new IllegalArgumentException("Meal not found: " + mealId));
        return entryRepo.findByMealId(mealId, page, size);
    }

    @Override
    @Transactional
    public void delete(long mealId, long entryId) {
        if (mealId <= 0) throw new IllegalArgumentException("mealId must be > 0");
        if (entryId <= 0) throw new IllegalArgumentException("entryId must be > 0");

        MealEntry entry = entryRepo.findById(entryId).orElseThrow(() -> new IllegalArgumentException("Entry not found: " + entryId));
        if (entry.getMealId() != mealId) throw new IllegalArgumentException("Entry does not belong to meal: " + mealId);

        entryRepo.delete(entryId);
        // Meal entries influence daily report calculations -> invalidate cache.
        dailyReportCache().invalidateAll().await().indefinitely();
    }

    @Override
    @Transactional
    public void update(UpdateMealEntryCommand command) {
        if (command == null) throw new IllegalArgumentException("command must not be null");
        if (command.mealId <= 0) throw new IllegalArgumentException("mealId must be > 0");
        if (command.entryId <= 0) throw new IllegalArgumentException("entryId must be > 0");

        // Ensure meal exists
        mealRepo.findById(command.mealId)
                .orElseThrow(() -> new IllegalArgumentException("Meal not found: " + command.mealId));

        // Ensure entry exists and belongs to meal
        MealEntry existing = entryRepo.findById(command.entryId)
                .orElseThrow(() -> new IllegalArgumentException("Entry not found: " + command.entryId));
        if (existing.getMealId() != command.mealId) {
            throw new IllegalArgumentException("Entry does not belong to meal: " + command.mealId);
        }

        // Validate optional updates
        if (command.foodId != null) {
            if (command.foodId <= 0) throw new IllegalArgumentException("foodId must be > 0");
            // validate food exists (repository adapter also checks, but this keeps domain/usecase error consistent)
            foodRepo.findById(command.foodId)
                    .orElseThrow(() -> new IllegalArgumentException("Food not found: " + command.foodId));
        }
        if (command.amountGrams != null && command.amountGrams <= 0) {
            throw new IllegalArgumentException("amountGrams must be > 0");
        }

        entryRepo.update(command.entryId, command.foodId, command.amountGrams);
        // Meal entries influence daily report calculations -> invalidate cache.
        dailyReportCache().invalidateAll().await().indefinitely();
    }
}