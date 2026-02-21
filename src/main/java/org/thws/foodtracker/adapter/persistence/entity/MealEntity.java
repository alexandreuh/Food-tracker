package org.thws.foodtracker.adapter.persistence.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "meals")
public class MealEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public LocalDate date;

    @Column(nullable = false)
    public String type; // enum name

    /**
     * Deleting a Meal should also delete its entries.
     * This avoids manual two-step deletes and matches expected UX.
     */
    @OneToMany(mappedBy = "meal", cascade = CascadeType.REMOVE, orphanRemoval = true)
    public java.util.List<MealEntryEntity> entries = new java.util.ArrayList<>();
}
