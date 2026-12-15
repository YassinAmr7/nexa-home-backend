package com.nexahome.state;

public interface DeviceContext {
    String deviceName();

    String statusMessage();

    boolean isPoweredOn();

    void powerOn();

    void powerOff();

    void applyVendorSetting(String key, Object value);

    // switch to another state, store its message and notify listeners (DB save + WebSocket push)
    void transitionTo(DeviceState next, String message);

    // tell listeners something changed without changing state
    void notifyChanged();
}
