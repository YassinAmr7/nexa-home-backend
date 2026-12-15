package com.nexahome.adapter;

import java.util.Map;

import com.nexahome.enums.DeviceStatus;

// Extra hooks used by the registry, the simulator and device status handling
public interface ManagedDevice extends SmartDevice {
    String getHomeId();

    String getStatusMessage();

    void reportFault(String reason);

    void goOffline();

    void reconnect();

    void injectReading(String metric, double value);

    Map<String, String> snapshotSettings();

    void restore(Map<String, String> settings, DeviceStatus status, String statusMessage);

    void setChangeListener(DeviceChangeListener listener);

    @FunctionalInterface
    interface DeviceChangeListener {
        void onDeviceChanged(ManagedDevice device);
    }
}
