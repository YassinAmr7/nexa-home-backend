package com.nexahome.builder;

import com.nexahome.service.DeviceRegistry;
import java.util.Objects;

public class SettingAction implements RuleAction {
    private final DeviceRegistry devices;
    private final String deviceId;
    private final String key;
    private final Object value;

    public SettingAction(DeviceRegistry devices, String deviceId, String key, Object value) {
        this.devices = Objects.requireNonNull(devices, "Device registry is required");
        if (deviceId == null || deviceId.isBlank()) throw new IllegalArgumentException("Action deviceId is required");
        if (key == null || key.isBlank()) throw new IllegalArgumentException("Setting key is required");
        this.deviceId = deviceId;
        this.key = key;
        this.value = Objects.requireNonNull(value, "Setting value is required");
    }

    @Override
    public void execute() {
        devices.require(deviceId).applySetting(key, value);
    }

    @Override
    public String describe() {
        return "set " + key + " to " + value + " on " + devices.find(deviceId).map(d -> d.getName()).orElse(deviceId);
    }
}
