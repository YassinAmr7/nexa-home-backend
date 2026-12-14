package com.nexahome.state;

import com.nexahome.enums.DeviceStatus;

// State pattern: the device delegates its behaviour to the current state
public interface DeviceState {
    DeviceStatus status();

    boolean isReachable();

    void turnOn(DeviceContext ctx);

    void turnOff(DeviceContext ctx);

    void applySetting(DeviceContext ctx, String key, Object value);

    default void reportFault(DeviceContext ctx, String reason) {
        ctx.transitionTo(FaultState.INSTANCE, "needs attention: " + reason);
    }

    default void goOffline(DeviceContext ctx) {
        ctx.transitionTo(OfflineState.INSTANCE, "unreachable");
    }

    default void reconnect(DeviceContext ctx) {
        ctx.transitionTo(forPower(ctx.isPoweredOn()), "");
    }

    static DeviceState forPower(boolean on) {
        return on ? OnlineState.INSTANCE : OffState.INSTANCE;
    }

    static DeviceState forStatus(DeviceStatus status, boolean poweredOn) {
        return switch (status) {
            case FAULT -> FaultState.INSTANCE;
            case OFFLINE -> OfflineState.INSTANCE;
            default -> forPower(poweredOn);
        };
    }
}
