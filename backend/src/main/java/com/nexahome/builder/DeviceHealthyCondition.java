package com.nexahome.builder;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.service.DeviceRegistry;

public class DeviceHealthyCondition implements ICondition {
    private final DeviceRegistry devices;
    private final String deviceId;

    public DeviceHealthyCondition(DeviceRegistry devices, String deviceId) {
        this.devices = devices;
        this.deviceId = deviceId;
    }

    @Override
    public boolean isMet() {
        DeviceStatus s = devices.require(deviceId).getStatus();
        return s == DeviceStatus.ONLINE || s == DeviceStatus.OFF;
    }
}