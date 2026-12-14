package com.nexahome.builder;

import com.nexahome.enums.DeviceStatus;
import com.nexahome.service.DeviceRegistry;
import java.util.Objects;

public class DeviceHealthyCondition implements ICondition {
    private final DeviceRegistry devices;
    private final String deviceId;

    public DeviceHealthyCondition(DeviceRegistry devices, String deviceId) {
        this.devices = Objects.requireNonNull(devices, "Device registry is required");
        if (deviceId == null || deviceId.isBlank()) throw new IllegalArgumentException("Condition deviceId is required");
        this.deviceId = deviceId;
    }

    @Override
    public boolean isMet() {
        DeviceStatus status = devices.require(deviceId).getStatus();
        return status == DeviceStatus.ONLINE || status == DeviceStatus.OFF;
    }
}
