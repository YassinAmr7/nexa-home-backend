package com.nexahome.builder;

import com.nexahome.service.DeviceRegistry;
import java.util.Objects;

public class SwitchAction implements RuleAction {
    private final DeviceRegistry devices;
    private final String deviceId;
    private final boolean turnOn;

    public SwitchAction(DeviceRegistry devices, String deviceId, boolean turnOn) {
        this.devices = Objects.requireNonNull(devices, "Device registry is required");
        if (deviceId == null || deviceId.isBlank()) throw new IllegalArgumentException("Action deviceId is required");
        this.deviceId = deviceId;
        this.turnOn = turnOn;
    }

    @Override
    public void execute() {
        var device = devices.require(deviceId);
        if (turnOn) device.turnOn(); else device.turnOff();
    }

    @Override
    public String describe() {
        return (turnOn ? "turn on " : "turn off ") + devices.find(deviceId).map(d -> d.getName()).orElse(deviceId);
    }
}
