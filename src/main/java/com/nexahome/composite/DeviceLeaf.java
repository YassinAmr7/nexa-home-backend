package com.nexahome.composite;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceStatus;
import java.util.List;

/** Leaf: one device, nothing inside it. */
public record DeviceLeaf(ManagedDevice device) implements HomeComponent {
    public String id() { return device.getId(); }

    public Type type() { return Type.DEVICE; }

    public String name() { return device.getName(); }

    public void turnOff() {
        // An offline device throws, so skip it
        if (device.getStatus() != DeviceStatus.OFFLINE) device.turnOff();
    }

    public void turnOn() {
        // A faulty device refuses to turn on and an offline one is unreachable, so skip both
        DeviceStatus status = device.getStatus();
        if (status == DeviceStatus.OFF) device.turnOn();
    }

    public double powerWatts() { return device.getCurrentPowerWatts(); }

    public List<ManagedDevice> devices() { return List.of(device); }

    public List<HomeComponent> children() { return List.of(); }
}
