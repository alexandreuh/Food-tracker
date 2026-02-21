package org.thws.foodtracker.application.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import io.quarkus.cache.Cache;
import io.quarkus.cache.CacheManager;
import org.thws.foodtracker.application.port.in.MealUseCase;
import org.thws.foodtracker.application.port.out.MealRepository;
import org.thws.foodtracker.domain.model.Meal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class MealService implements MealUseCase {

    private final MealRepository repo;
    private final CacheManager cacheManager;

    @Inject
    public MealService(MealRepository repo, CacheManager cacheManager) {
        this.repo = repo;
        this.cacheManager = cacheManager;
    }

    /** Convenience constructor for unit tests (no Quarkus container). */
    public MealService(MealRepository repo) {
        this(repo, null);
    }

    private java.util.Optional<Cache> dailyReportCache() {
        return cacheManager == null ? java.util.Optional.empty() : cacheManager.getCache("daily-report");
    }

    @Override
    @Transactional
    public Meal create(LocalDate date, Meal.MealType type) {
        if (date == null) throw new IllegalArgumentException("Meal date must not be null");
        if (type == null) throw new IllegalArgumentException("Meal type must not be null");
        return repo.save(new Meal(null, date, type));
    }

    @Override
    public Optional<Meal> getById(long id) {
        if (id <= 0) throw new IllegalArgumentException("Meal id must be > 0");
        return repo.findById(id);
    }

    @Override
    public List<Meal> list(LocalDate date, Meal.MealType type, int page, int size) {
        if (page < 0) page = 0;
        if (size <= 0) size = 50;
        return repo.list(date, type, page, size);
    }

    
    @Override
    @Transactional
    public void update(UpdateMealCommand command) {
        if (command == null) throw new IllegalArgumentException("Command must not be null");
        if (command.id <= 0) throw new IllegalArgumentException("Meal id must be > 0");

        Meal existing = repo.findById(command.id).orElseThrow(() -> new IllegalArgumentException("Meal not found: " + command.id));

        var newDate = existing.getDate();
        var newType = existing.getType();

        if (command.date != null && !command.date.isBlank()) {
            newDate = java.time.LocalDate.parse(command.date);
        }
        if (command.type != null && !command.type.isBlank()) {
            newType = Meal.MealType.valueOf(command.type);
        }

        Meal updated = new Meal(command.id, newDate, newType);
        repo.update(command.id, updated);
    }

    @Override
    @Transactional
    public void delete(long id) {
        if (id <= 0) throw new IllegalArgumentException("Meal id must be > 0");
        repo.delete(id);

        // Deleting a meal cascades deletion of its entries (JPA) => invalidate report cache.
        dailyReportCache().ifPresent(c -> c.invalidateAll().await().indefinitely());
    }
}