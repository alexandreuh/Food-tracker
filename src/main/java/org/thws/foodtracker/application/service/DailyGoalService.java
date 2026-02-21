package org.thws.foodtracker.application.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import io.quarkus.cache.Cache;
import io.quarkus.cache.CacheManager;
import org.thws.foodtracker.application.port.in.DailyGoalUseCase;
import org.thws.foodtracker.application.port.out.DailyGoalRepository;
import org.thws.foodtracker.domain.model.DailyGoal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class DailyGoalService implements DailyGoalUseCase {

    private final DailyGoalRepository repo;
    private final CacheManager cacheManager;

    @Inject
    public DailyGoalService(DailyGoalRepository repo, CacheManager cacheManager) {
        this.repo = repo;
        this.cacheManager = cacheManager;
    }

    private Cache dailyReportCache() {
        return cacheManager.getCache("daily-report").orElseThrow();
    }

    @Override
    @Transactional
    public DailyGoal setOrUpdate(LocalDate date, double targetCalories, double targetProtein, double targetCarbs, double targetFat) {
        if (date == null) throw new IllegalArgumentException("date must not be null");
        if (targetCalories < 0 || targetProtein < 0 || targetCarbs < 0 || targetFat < 0) {
            throw new IllegalArgumentException("Targets must not be negative");
        }
        DailyGoal saved = repo.save(new DailyGoal(date, targetCalories, targetProtein, targetCarbs, targetFat));
        // Goals influence daily report calculations -> invalidate cache.
        dailyReportCache().invalidateAll().await().indefinitely();
        return saved;
    }

    @Override
    public Optional<DailyGoal> get(LocalDate date) {
        if (date == null) throw new IllegalArgumentException("date must not be null");
        return repo.findByDate(date);
    }

    @Override
    public List<DailyGoal> list(LocalDate from, LocalDate to, int page, int size) {
        if (page < 0) page = 0;
        if (size <= 0) size = 50;
        return repo.list(from, to, page, size);
    }

    @Override
    @Transactional
    public void delete(LocalDate date) {
        if (date == null) throw new IllegalArgumentException("date must not be null");
        repo.deleteByDate(date);
        // Goals influence daily report calculations -> invalidate cache.
        dailyReportCache().invalidateAll().await().indefinitely();
    }
}