package com.nexahome.composite;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceStatus;
import java.util.List;

/** Leaf: one device, nothing inside it. */
public record DeviceLeaf(ManagedDevice device) implements HomeComponent {
    public String name() { return device.getName(); }

    public void turnOff() {
        // An offline device throws, so skip it
        if (device.getStatus() != DeviceStatus.OFFLINE) device.turnOff();
    }

    public double powerWatts() { return device.getCurrentPowerWatts(); }

    public List<ManagedDevice> devices() { return List.of(device); }
}
