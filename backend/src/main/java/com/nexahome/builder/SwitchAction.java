package com.nexahome.builder;

import com.nexahome.service.DeviceRegistry;

public class SwitchAction implements RuleAction {
    private final DeviceRegistry devices;
    private final String deviceId;
    private final boolean turnOn;

    public SwitchAction(DeviceRegistry devices, String deviceId, boolean turnOn) {
        this.devices = devices;
        this.deviceId = deviceId;
        this.turnOn = turnOn;
    }

    @Override
    public void execute() {
        var device = devices.require(deviceId);
        if (turnOn) device.turnOn();
        else device.turnOff();
    }
}