package org.thws.foodtracker.adapter.persistence.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.thws.foodtracker.adapter.persistence.entity.FoodEntity;
import org.thws.foodtracker.adapter.persistence.entity.MealEntity;
import org.thws.foodtracker.adapter.persistence.entity.MealEntryEntity;
import org.thws.foodtracker.application.port.out.MealEntryRepository;
import org.thws.foodtracker.domain.model.Food;
import org.thws.foodtracker.domain.model.MealEntry;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class MealEntryRepositoryJpa implements MealEntryRepository {

    @Inject EntityManager em;

    @Override
    public MealEntry save(MealEntry entry) {
        MealEntity meal = em.find(MealEntity.class, entry.getMealId());
        FoodEntity food = em.find(FoodEntity.class, entry.getFood().getId());
        if (meal == null) throw new IllegalArgumentException("Meal not found in DB");
        if (food == null) throw new IllegalArgumentException("Food not found in DB");

        MealEntryEntity e = new MealEntryEntity();
        e.meal = meal;
        e.food = food;
        e.amountGrams = entry.getAmountGrams();
        em.persist(e);
        em.flush();

        return entry.withId(e.id);
    }

    @Override
    public Optional<MealEntry> findById(long id) {
        MealEntryEntity e = em.find(MealEntryEntity.class, id);
        return e == null ? Optional.empty() : Optional.of(toDomain(e));
    }

    @Override
    public List<MealEntry> findByMealId(long mealId, int page, int size) {
        TypedQuery<MealEntryEntity> q = em.createQuery(
                // Stable ordering is important for paging: without ORDER BY, result order is undefined
                // and clients may see items "jump" between pages.
                "select e from MealEntryEntity e where e.meal.id = :mid order by e.id desc",
                MealEntryEntity.class);
        q.setParameter("mid", mealId);
        q.setFirstResult(page * size);
        q.setMaxResults(size);
        return q.getResultList().stream().map(this::toDomain).toList();
    }

    
    @Override
    public MealEntry update(long id, Long foodId, Double amountGrams) {
        MealEntryEntity e = em.find(MealEntryEntity.class, id);
        if (e == null) throw new IllegalArgumentException("Entry not found: " + id);

        if (foodId != null) {
            FoodEntity food = em.find(FoodEntity.class, foodId);
            if (food == null) throw new IllegalArgumentException("Food not found: " + foodId);
            e.food = food;
        }
        if (amountGrams != null) {
            e.amountGrams = amountGrams;
        }

        em.flush();
        return toDomain(e);
    }

    @Override
    public void delete(long id) {
        MealEntryEntity e = em.find(MealEntryEntity.class, id);
        if (e != null) em.remove(e);
    }

    @Override
    public boolean existsByFoodId(long foodId) {
        Long count = em.createQuery(
                        "select count(e) from MealEntryEntity e where e.food.id = :fid", Long.class)
                .setParameter("fid", foodId)
                .setMaxResults(1)
                .getSingleResult();
        return count != null && count > 0;
    }

    private MealEntry toDomain(MealEntryEntity e) {
        Food f = new Food(e.food.id, e.food.name, e.food.caloriesPer100g, e.food.proteinPer100g, e.food.carbsPer100g, e.food.fatPer100g);
        return new MealEntry(e.id, e.meal.id, f, e.amountGrams);
    }
}
