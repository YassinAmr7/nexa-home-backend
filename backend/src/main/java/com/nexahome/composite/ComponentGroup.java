package com.nexahome.composite;

import com.nexahome.adapter.ManagedDevice;
import java.util.ArrayList;
import java.util.List;

/** Composite: a home, floor, room or group. */
public class ComponentGroup implements HomeComponent {
    private final String name;
    private final List<HomeComponent> children = new ArrayList<>();

    public ComponentGroup(String name) { this.name = name; }

    public void add(HomeComponent child) { children.add(child); }

    public String name() { return name; }

    public void turnOff() { children.forEach(HomeComponent::turnOff); }

    public double powerWatts() {
        return children.stream().mapToDouble(HomeComponent::powerWatts).sum();
    }

    public List<ManagedDevice> devices() {
        return children.stream().flatMap(c -> c.devices().stream()).toList();
    }
}
