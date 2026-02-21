package org.thws.foodtracker.adapter.persistence.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "foods", uniqueConstraints = @UniqueConstraint(columnNames = "name"))
public class FoodEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public String name;

    public double caloriesPer100g;
    public double proteinPer100g;
    public double carbsPer100g;
    public double fatPer100g;
}