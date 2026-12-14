package com.nexahome.composite;

import java.util.Map;
import com.nexahome.command.DeviceCommand;
import com.nexahome.command.TurnOffCommand;
import com.nexahome.enums.DeviceKind;
import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceStatus;
import java.util.List;

/** Leaf: one device, nothing inside it. */
public record DeviceLeaf(ManagedDevice device) implements HomeComponent {
    public String name() { return device.getName(); }

    public void turnOff(Map<String, DeviceCommand> batch) {
        // Sensors and plugs (the fridge) stay on; offline devices cannot be reached
        boolean switchable = device.getKind() == DeviceKind.LIGHT || device.getKind() == DeviceKind.CLIMATE;
        if (switchable && device.getStatus() != DeviceStatus.OFFLINE) {
            batch.put(device.getId(), new TurnOffCommand(device));
        }
    }

    public double powerWatts() { return device.getCurrentPowerWatts(); }

    public List<ManagedDevice> devices() { return List.of(device); }
}
