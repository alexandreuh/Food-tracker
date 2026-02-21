package org.thws.foodtracker.adapter.persistence.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "daily_goals")
public class DailyGoalEntity {
    @Id
    public LocalDate date;

    public double targetCalories;
    public double targetProtein;
    public double targetCarbs;
    public double targetFat;
}
