package com.nexahome.state;

public interface DeviceContext {
    String deviceName();

    String statusMessage();

    boolean isPoweredOn();

    void powerOn();

    void powerOff();

    void applyVendorSetting(String key, Object value);

    void transitionTo(DeviceState next, String message);

    void notifyChanged();
}
