package org.thws.foodtracker.adapter.persistence.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "meal_entries")
public class MealEntryEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false)
    public MealEntity meal;

    @ManyToOne(optional = false)
    public FoodEntity food;

    public double amountGrams;
}
