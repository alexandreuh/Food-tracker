package org.thws.foodtracker.adapter.persistence.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.thws.foodtracker.adapter.persistence.entity.FoodEntity;
import org.thws.foodtracker.application.port.out.FoodRepository;
import org.thws.foodtracker.domain.model.Food;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class FoodRepositoryJpa implements FoodRepository {

    @Inject EntityManager em;

    @Override
    public Food save(Food food) {
        FoodEntity e = new FoodEntity();
        e.name = food.getName();
        e.caloriesPer100g = food.getCaloriesPer100g();
        e.proteinPer100g = food.getProteinPer100g();
        e.carbsPer100g = food.getCarbsPer100g();
        e.fatPer100g = food.getFatPer100g();
        em.persist(e);
        em.flush();
        return food.withId(e.id);
    }

    @Override
    public Optional<Food> findById(long id) {
        FoodEntity e = em.find(FoodEntity.class, id);
        return e == null ? Optional.empty() : Optional.of(toDomain(e));
    }

    @Override
    public Optional<Food> findByNameIgnoreCase(String name) {
        TypedQuery<FoodEntity> q = em.createQuery(
                "select f from FoodEntity f where lower(f.name) = lower(:name)", FoodEntity.class);
        q.setParameter("name", name);
        return q.getResultStream().findFirst().map(this::toDomain);
    }

    @Override
    public List<Food> list(String nameFilter, int page, int size) {
        String base = "select f from FoodEntity f";
        String where = (nameFilter != null && !nameFilter.isBlank()) ? " where lower(f.name) like lower(:p)" : "";
        String order = " order by f.name asc";

        TypedQuery<FoodEntity> q = em.createQuery(base + where + order, FoodEntity.class);
        if (!where.isBlank()) q.setParameter("p", "%" + nameFilter.trim() + "%");

        q.setFirstResult(page * size);
        q.setMaxResults(size);

        return q.getResultList().stream().map(this::toDomain).toList();
    }

    
    @Override
    public Food update(long id, Food food) {
        FoodEntity e = em.find(FoodEntity.class, id);
        if (e == null) throw new IllegalArgumentException("Food not found: " + id);

        e.name = food.getName();
        e.caloriesPer100g = food.getCaloriesPer100g();
        e.proteinPer100g = food.getProteinPer100g();
        e.carbsPer100g = food.getCarbsPer100g();
        e.fatPer100g = food.getFatPer100g();

        em.flush();
        return toDomain(e);
    }

    @Override
    public void delete(long id) {
        FoodEntity e = em.find(FoodEntity.class, id);
        if (e != null) em.remove(e);
    }

    private Food toDomain(FoodEntity e) {
        return new Food(e.id, e.name, e.caloriesPer100g, e.proteinPer100g, e.carbsPer100g, e.fatPer100g);
    }
}
