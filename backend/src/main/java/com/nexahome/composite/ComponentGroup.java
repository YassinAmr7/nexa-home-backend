package com.nexahome.composite;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.command.DeviceCommand;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Composite: a home, floor, room or group. */
public class ComponentGroup implements HomeComponent {
    private final String name;
    private final List<HomeComponent> children = new ArrayList<>();

    public ComponentGroup(String name) { this.name = name; }

    public void add(HomeComponent child) { children.add(child); }

    public String name() { return name; }

    @Override
    public void turnOff(Map<String, DeviceCommand> batch) {
        children.forEach(c -> c.turnOff(batch));
    }

    @Override
    public void turnOn(Map<String, DeviceCommand> batch) {
        children.forEach(c -> c.turnOn(batch));
    }

    @Override
    public double powerWatts() {
        return children.stream().mapToDouble(HomeComponent::powerWatts).sum();
    }

    @Override
    public List<ManagedDevice> devices() {
        return children.stream().flatMap(c -> c.devices().stream()).toList();
    }
}