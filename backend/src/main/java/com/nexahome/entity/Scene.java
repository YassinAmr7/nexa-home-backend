package com.nexahome.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "scene")
public class Scene {
    @Id private String id;
    private String homeId;
    private String name;
    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn
    private List<SceneStep> steps = new ArrayList<>();

    protected Scene() { }

    public Scene(String id, String homeId, String name, List<SceneStep> steps) {
        this.id = id;
        this.homeId = homeId;
        this.name = name;
        this.steps = new ArrayList<>(steps);
    }

    public void update(String name, List<SceneStep> steps) {
        this.name = name;
        this.steps.clear();
        this.steps.addAll(steps);
    }

    public String getId() { return id; }
    public String getHomeId() { return homeId; }
    public String getName() { return name; }
    public List<SceneStep> getSteps() { return steps; }
}
