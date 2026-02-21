package org.thws.foodtracker.application.port.in;

import org.thws.foodtracker.domain.model.Food;

import java.util.List;
import java.util.Optional;

public interface FoodUseCase {
    Food create(CreateFoodCommand command);
    Optional<Food> getById(long id);

    List<Food> list(String nameFilter, int page, int size);
    void delete(long id);

    void update(UpdateFoodCommand command);

    final class CreateFoodCommand {
        public final String name;
        public final double caloriesPer100g;
        public final double proteinPer100g;
        public final double carbsPer100g;
        public final double fatPer100g;

        public CreateFoodCommand(String name, double caloriesPer100g, double proteinPer100g, double carbsPer100g, double fatPer100g) {
            this.name = name;
            this.caloriesPer100g = caloriesPer100g;
            this.proteinPer100g = proteinPer100g;
            this.carbsPer100g = carbsPer100g;
            this.fatPer100g = fatPer100g;
            final class UpdateFoodCommand {
        public final long id;
        public final String name;
        public final double caloriesPer100g;
        public final double proteinPer100g;
        public final double carbsPer100g;
        public final double fatPer100g;

        public UpdateFoodCommand(long id, String name, double caloriesPer100g, double proteinPer100g, double carbsPer100g, double fatPer100g) {
            this.id = id;
            this.name = name;
            this.caloriesPer100g = caloriesPer100g;
            this.proteinPer100g = proteinPer100g;
            this.carbsPer100g = carbsPer100g;
            this.fatPer100g = fatPer100g;
        }
    }
}
        final class UpdateFoodCommand {
        public final long id;
        public final String name;
        public final double caloriesPer100g;
        public final double proteinPer100g;
        public final double carbsPer100g;
        public final double fatPer100g;

        public UpdateFoodCommand(long id, String name, double caloriesPer100g, double proteinPer100g, double carbsPer100g, double fatPer100g) {
            this.id = id;
            this.name = name;
            this.caloriesPer100g = caloriesPer100g;
            this.proteinPer100g = proteinPer100g;
            this.carbsPer100g = carbsPer100g;
            this.fatPer100g = fatPer100g;
        }
    }
}
    final class UpdateFoodCommand {
        public final long id;
        public final String name;
        public final double caloriesPer100g;
        public final double proteinPer100g;
        public final double carbsPer100g;
        public final double fatPer100g;

        public UpdateFoodCommand(long id, String name, double caloriesPer100g, double proteinPer100g, double carbsPer100g, double fatPer100g) {
            this.id = id;
            this.name = name;
            this.caloriesPer100g = caloriesPer100g;
            this.proteinPer100g = proteinPer100g;
            this.carbsPer100g = carbsPer100g;
            this.fatPer100g = fatPer100g;
        }
    }
}
