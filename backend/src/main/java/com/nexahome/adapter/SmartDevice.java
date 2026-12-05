package com.nexahome.adapter;

import java.util.Map;

import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.DeviceStatus;

// Common interface for all devices (Target of the Adapter pattern)
public interface SmartDevice {
    String getId();

    String getName();

    DeviceKind getKind();

    String getVendor();

    String getRoomId();

    DeviceStatus getStatus();

    void turnOn();

    void turnOff();

    void applySetting(String key, Object value);

    Map<String, Object> getReadings();

    double getCurrentPowerWatts();
}
