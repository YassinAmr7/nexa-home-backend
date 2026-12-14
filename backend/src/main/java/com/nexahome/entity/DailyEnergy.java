package com.nexahome.entity;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "daily_energy", uniqueConstraints = @UniqueConstraint(columnNames = {"home_id", "usage_date"}))
public class DailyEnergy {
    @Id
    private String id;

    @Column(nullable = false)
    private String homeId;

    @Column(name = "usage_date", nullable = false)
    private LocalDate day;

    private double kwh;

    protected DailyEnergy() {
    }

    public DailyEnergy(String homeId, LocalDate day) {
        this.id = UUID.randomUUID().toString();
        this.homeId = homeId;
        this.day = day;
    }

    public LocalDate getDay() {
        return day;
    }

    public double getKwh() {
        return kwh;
    }

    public void add(double kwh) {
        this.kwh += kwh;
    }
}
