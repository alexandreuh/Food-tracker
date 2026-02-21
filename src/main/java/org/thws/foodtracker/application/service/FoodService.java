package org.thws.foodtracker.application.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import io.quarkus.cache.Cache;
import io.quarkus.cache.CacheManager;
import io.quarkus.cache.CacheResult;
import org.thws.foodtracker.application.port.in.FoodUseCase;
import org.thws.foodtracker.application.port.out.FoodRepository;
import org.thws.foodtracker.application.port.out.MealEntryRepository;
import org.thws.foodtracker.domain.model.Food;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class FoodService implements FoodUseCase {

    private final FoodRepository repo;
    private final MealEntryRepository mealEntryRepo;
    /**
     * CacheManager is optional for pure unit tests.
     * In the real application it is provided by Quarkus.
     */
    private final CacheManager cacheManager;

    @Inject
    public FoodService(FoodRepository repo, MealEntryRepository mealEntryRepo, CacheManager cacheManager) {
        this.repo = repo;
        this.mealEntryRepo = mealEntryRepo;
        this.cacheManager = cacheManager;
    }

    /**
     * Convenience constructor for unit tests (no Quarkus container).
     */
    public FoodService(FoodRepository repo) {
        this(repo, null, null);
    }

    private Optional<Cache> foodByIdCache() {
        return cacheManager == null ? Optional.empty() : cacheManager.getCache("food-by-id");
    }

    private Optional<Cache> foodsListCache() {
        return cacheManager == null ? Optional.empty() : cacheManager.getCache("foods-list");
    }

    private static void invalidateAllIfPresent(Optional<Cache> cacheOpt) {
        cacheOpt.ifPresent(c -> c.invalidateAll().await().indefinitely());
    }

    private static void invalidateKeyIfPresent(Optional<Cache> cacheOpt, Object key) {
        cacheOpt.ifPresent(c -> c.invalidate(key).await().indefinitely());
    }

    @Override
    @Transactional
    public Food create(CreateFoodCommand command) {
        if (command == null) throw new IllegalArgumentException("Command must not be null");

        repo.findByNameIgnoreCase(command.name).ifPresent(existing -> {
            throw new DuplicateFoodNameException(command.name);
        });

        Food food = new Food(
                null,
                command.name,
                command.caloriesPer100g,
                command.proteinPer100g,
                command.carbsPer100g,
                command.fatPer100g
        );

        Food created = repo.save(food);

        // Invalidate list cache; newly created food changes collection representation.
        invalidateAllIfPresent(foodsListCache());
        return created;
    }

    @Override
    @CacheResult(cacheName = "food-by-id")
    public Optional<Food> getById(long id) {
        if (id <= 0) throw new IllegalArgumentException("Food id must be > 0");
        return repo.findById(id);
    }

    @Override
    @CacheResult(cacheName = "foods-list")
    public List<Food> list(String nameFilter, int page, int size) {
        return repo.list(nameFilter, page, size);
    }

    
    @Override
    @Transactional
    public void update(UpdateFoodCommand command) {
        if (command == null) throw new IllegalArgumentException("Command must not be null");
        if (command.id <= 0) throw new IllegalArgumentException("Food id must be > 0");
        if (command.name == null || command.name.isBlank()) throw new IllegalArgumentException("Food name must not be blank");

        // if name changes, ensure no duplicate (case-insensitive) except same id
        repo.findByNameIgnoreCase(command.name).ifPresent(existing -> {
            if (existing.getId() != command.id) {
                throw new DuplicateFoodNameException(command.name);
            }
        });

        Food updated = new Food(
                command.id,
                command.name,
                command.caloriesPer100g,
                command.proteinPer100g,
                command.carbsPer100g,
                command.fatPer100g
        );

        repo.update(command.id, updated);

        // Invalidate caches affected by the update.
        invalidateKeyIfPresent(foodByIdCache(), command.id);
        invalidateAllIfPresent(foodsListCache());
    }

    @Override
    @Transactional
    public void delete(long id) {
        if (id <= 0) throw new IllegalArgumentException("Food id must be > 0");

        // Option A: Disallow deleting foods that are referenced by meal entries.
        // This prevents accidental loss of historical data.
        if (mealEntryRepo != null && mealEntryRepo.existsByFoodId(id)) {
            throw new FoodInUseException(id);
        }

        repo.delete(id);

        // Invalidate caches affected by the delete.
        invalidateKeyIfPresent(foodByIdCache(), id);
        invalidateAllIfPresent(foodsListCache());
    }

    public static final class DuplicateFoodNameException extends RuntimeException {
        public DuplicateFoodNameException(String name) {
            super("Food with name already exists: " + name);
        }
    }

    /**
     * Thrown when trying to delete a Food that is still referenced by at least one MealEntry.
     */
    public static final class FoodInUseException extends RuntimeException {
        public FoodInUseException(long foodId) {
            super("Food is used by meal entries and cannot be deleted: " + foodId);
        }
    }
}
