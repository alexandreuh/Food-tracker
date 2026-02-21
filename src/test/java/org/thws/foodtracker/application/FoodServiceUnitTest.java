package org.thws.foodtracker.application;

import org.junit.jupiter.api.Test;
import org.thws.foodtracker.application.port.out.FoodRepository;
import org.thws.foodtracker.application.service.FoodService;
import org.thws.foodtracker.domain.model.Food;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for application logic (use-cases) using an in-memory repository stub.
 * No Quarkus container or database required.
 */
public class FoodServiceUnitTest {

    private static final class InMemoryFoodRepo implements FoodRepository {
        private long seq = 1;
        private final Map<Long, Food> byId = new HashMap<>();

        @Override
        public Food save(Food food) {
            long id = seq++;
            Food stored = food.withId(id);
            byId.put(id, stored);
            return stored;
        }

        @Override
        public Optional<Food> findById(long id) {
            return Optional.ofNullable(byId.get(id));
        }

        @Override
        public Optional<Food> findByNameIgnoreCase(String name) {
            if (name == null) return Optional.empty();
            return byId.values().stream()
                    .filter(f -> f.getName().equalsIgnoreCase(name))
                    .findFirst();
        }

        @Override
        public List<Food> list(String nameFilter, int page, int size) {
            List<Food> all = new ArrayList<>(byId.values());
            all.sort(Comparator.comparingLong(f -> f.getId() == null ? 0 : f.getId()));

            if (nameFilter != null && !nameFilter.isBlank()) {
                String nf = nameFilter.toLowerCase(Locale.ROOT);
                all.removeIf(f -> !f.getName().toLowerCase(Locale.ROOT).contains(nf));
            }

            int from = Math.max(0, page) * Math.max(1, size);
            if (from >= all.size()) return List.of();
            int to = Math.min(all.size(), from + Math.max(1, size));
            return all.subList(from, to);
        }

        @Override
        public Food update(long id, Food updated) {
            if (!byId.containsKey(id)) throw new IllegalArgumentException("Food not found: " + id);
            Food stored = updated.withId(id);
            byId.put(id, stored);
            return stored;
        }

        @Override
        public void delete(long id) {
            byId.remove(id);
        }
    }

    @Test
    void create_rejects_duplicate_names_case_insensitive() {
        InMemoryFoodRepo repo = new InMemoryFoodRepo();

        // Use the unit-test constructor (no Quarkus CacheManager needed).
        FoodService service = new FoodService(repo);

        FoodService.CreateFoodCommand c1 = new FoodService.CreateFoodCommand("Apple", 52, 0.3, 14, 0.2);
        service.create(c1);

        FoodService.CreateFoodCommand c2 = new FoodService.CreateFoodCommand("aPpLe", 60, 1, 10, 1);
        assertThrows(FoodService.DuplicateFoodNameException.class, () -> service.create(c2));
    }
}
