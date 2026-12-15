package com.nexahome.composite;

import com.nexahome.adapter.ManagedDevice;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Composite: a home, floor, room or device group. It holds other components, groups or devices. */
public class ComponentGroup implements HomeComponent {
    private final String id;
    private final Type type;
    private final String name;
    private final List<HomeComponent> children = new ArrayList<>();

    public ComponentGroup(String id, Type type, String name) {
        if (type == Type.DEVICE) throw new IllegalArgumentException("A group cannot be of type DEVICE");
        this.id = id;
        this.type = type;
        this.name = name;
    }

    public void add(HomeComponent child) { children.add(child); }

    public void remove(HomeComponent child) { children.remove(child); }

    public String id() { return id; }

    public Type type() { return type; }

    public String name() { return name; }

    public void turnOff() { children.forEach(HomeComponent::turnOff); }

    public void turnOn() { children.forEach(HomeComponent::turnOn); }

    public double powerWatts() {
        return children.stream().mapToDouble(HomeComponent::powerWatts).sum();
    }

    public List<ManagedDevice> devices() {
        return children.stream().flatMap(c -> c.devices().stream()).toList();
    }

    public List<HomeComponent> children() { return Collections.unmodifiableList(children); }
}
