package org.thws.foodtracker.adapter.persistence.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.thws.foodtracker.adapter.persistence.entity.DailyGoalEntity;
import org.thws.foodtracker.application.port.out.DailyGoalRepository;
import org.thws.foodtracker.domain.model.DailyGoal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class DailyGoalRepositoryJpa implements DailyGoalRepository {

    @Inject EntityManager em;

    @Override
    public DailyGoal save(DailyGoal goal) {
        DailyGoalEntity e = em.find(DailyGoalEntity.class, goal.getDate());
        if (e == null) {
            e = new DailyGoalEntity();
            e.date = goal.getDate();
        }
        e.targetCalories = goal.getTargetCalories();
        e.targetProtein = goal.getTargetProtein();
        e.targetCarbs = goal.getTargetCarbs();
        e.targetFat = goal.getTargetFat();
        em.merge(e);
        return goal;
    }

    @Override
    public Optional<DailyGoal> findByDate(LocalDate date) {
        DailyGoalEntity e = em.find(DailyGoalEntity.class, date);
        return e == null ? Optional.empty() : Optional.of(new DailyGoal(e.date, e.targetCalories, e.targetProtein, e.targetCarbs, e.targetFat));
    }

    @Override
    public List<DailyGoal> list(LocalDate from, LocalDate to, int page, int size) {
        String base = "select g from DailyGoalEntity g";
        StringBuilder where = new StringBuilder();
        if (from != null) {
            where.append(where.length() == 0 ? " where" : " and");
            where.append(" g.date >= :from");
        }
        if (to != null) {
            where.append(where.length() == 0 ? " where" : " and");
            where.append(" g.date <= :to");
        }
        String order = " order by g.date desc";

        TypedQuery<DailyGoalEntity> q = em.createQuery(base + where + order, DailyGoalEntity.class);
        if (from != null) q.setParameter("from", from);
        if (to != null) q.setParameter("to", to);
        q.setFirstResult(page * size);
        q.setMaxResults(size);

        return q.getResultList().stream()
                .map(e -> new DailyGoal(e.date, e.targetCalories, e.targetProtein, e.targetCarbs, e.targetFat))
                .toList();
    }

    @Override
    public void deleteByDate(LocalDate date) {
        DailyGoalEntity e = em.find(DailyGoalEntity.class, date);
        if (e != null) em.remove(e);
    }
}
