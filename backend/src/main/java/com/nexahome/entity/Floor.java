package com.nexahome.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "home_floor")
public class Floor {
    @Id private String id;
    private String homeId;
    private String name;

    protected Floor() { } // required by JPA

    public Floor(String id, String homeId, String name) {
        this.id = id;
        this.homeId = homeId;
        this.name = name;
    }

    public String getId() { return id; }
    public String getHomeId() { return homeId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
