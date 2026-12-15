package com.nexahome.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "home_room")
public class Room {
    @Id private String id;
    private String floorId;
    private String name;

    protected Room() { } // required by JPA

    public Room(String id, String floorId, String name) {
        this.id = id;
        this.floorId = floorId;
        this.name = name;
    }

    public String getId() { return id; }
    public String getFloorId() { return floorId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
