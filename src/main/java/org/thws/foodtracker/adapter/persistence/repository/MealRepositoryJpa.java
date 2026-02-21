package org.thws.foodtracker.adapter.persistence.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.thws.foodtracker.adapter.persistence.entity.MealEntity;
import org.thws.foodtracker.application.port.out.MealRepository;
import org.thws.foodtracker.domain.model.Meal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class MealRepositoryJpa implements MealRepository {

    @Inject EntityManager em;

    @Override
    public Meal save(Meal meal) {
        MealEntity e = new MealEntity();
        e.date = meal.getDate();
        e.type = meal.getType().name();
        em.persist(e);
        em.flush();
        return meal.withId(e.id);
    }

    @Override
    public Optional<Meal> findById(long id) {
        MealEntity e = em.find(MealEntity.class, id);
        return e == null ? Optional.empty() : Optional.of(toDomain(e));
    }

    @Override
    public List<Meal> findByDate(LocalDate date) {
        TypedQuery<MealEntity> q = em.createQuery("select m from MealEntity m where m.date = :d", MealEntity.class);
        q.setParameter("d", date);
        return q.getResultList().stream().map(this::toDomain).toList();
    }

    @Override
    public List<Meal> list(LocalDate date, Meal.MealType type, int page, int size) {
        String base = "select m from MealEntity m";
        boolean hasDate = date != null;
        boolean hasType = type != null;

        String where = "";
        if (hasDate && hasType) {
            where = " where m.date = :d and m.type = :t";
        } else if (hasDate) {
            where = " where m.date = :d";
        } else if (hasType) {
            where = " where m.type = :t";
        }
        String order = " order by m.date desc, m.id desc";

        TypedQuery<MealEntity> q = em.createQuery(base + where + order, MealEntity.class);
        if (hasDate) q.setParameter("d", date);
        if (hasType) q.setParameter("t", type.name());
        q.setFirstResult(page * size);
        q.setMaxResults(size);
        return q.getResultList().stream().map(this::toDomain).toList();
    }

    
    @Override
    public Meal update(long id, Meal meal) {
        MealEntity e = em.find(MealEntity.class, id);
        if (e == null) throw new IllegalArgumentException("Meal not found: " + id);
        e.date = meal.getDate();
        e.type = meal.getType().name();
        em.flush();
        return toDomain(e);
    }

    @Override
    public void delete(long id) {
        MealEntity e = em.find(MealEntity.class, id);
        if (e != null) em.remove(e);
    }

    private Meal toDomain(MealEntity e) {
        return new Meal(e.id, e.date, Meal.MealType.valueOf(e.type));
    }
}
