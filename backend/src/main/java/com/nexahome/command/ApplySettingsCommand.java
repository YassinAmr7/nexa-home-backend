package com.nexahome.command;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceStatus;
import java.util.LinkedHashMap;
import java.util.Map;

/** Changes settings (brightness, setpoint) and remembers the old values. */
public class ApplySettingsCommand implements DeviceCommand {
    private final ManagedDevice device;
    private final Map<String, Object> settings;
    private final Map<String, Object> oldValues = new LinkedHashMap<>();
    private boolean wasOn;

    public ApplySettingsCommand(ManagedDevice device, Map<String, Object> settings) {
        this.device = device;
        this.settings = settings;
    }

    @Override
    public void execute() {
        wasOn = device.getStatus() == DeviceStatus.ONLINE;
        Map<String, Object> readings = device.getReadings();
        oldValues.clear();
        settings.keySet().forEach(key -> {
            if (readings.containsKey(key)) oldValues.put(key, readings.get(key));
        });
        try {
            settings.forEach(device::applySetting);
        } catch (RuntimeException e) {
            undo(); // put back anything already changed
            throw e;
        }
    }

    @Override
    public void undo() {
        DeviceStatus status = device.getStatus();
        if (status == DeviceStatus.FAULT || status == DeviceStatus.OFFLINE) return;
        oldValues.forEach(device::applySetting);
        if (wasOn && device.getStatus() == DeviceStatus.OFF) device.turnOn();
        if (!wasOn && device.getStatus() == DeviceStatus.ONLINE) device.turnOff();
    }

    @Override
    public String describe() { return "apply settings " + settings + " to " + device.getName(); }
}
