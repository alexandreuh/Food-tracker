package org.thws.foodtracker.application.port.out;

import org.thws.foodtracker.domain.model.Food;

import java.util.List;
import java.util.Optional;

public interface FoodRepository {
    Food save(Food food);
    Optional<Food> findById(long id);
    Optional<Food> findByNameIgnoreCase(String name);
    List<Food> list(String nameFilter, int page, int size);
    void delete(long id);
    Food update(long id, Food food);
}
