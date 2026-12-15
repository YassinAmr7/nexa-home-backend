package com.nexahome.state;

import com.nexahome.enums.DeviceStatus;
import com.nexahome.exception.DeviceUnavailableException;

public final class OfflineState implements DeviceState {
    public static final OfflineState INSTANCE = new OfflineState();
    private static final String REASON = "unreachable";

    private OfflineState() {
    }

    @Override
    public DeviceStatus status() {
        return DeviceStatus.OFFLINE;
    }

    @Override
    public boolean isReachable() {
        return false;
    }

    @Override
    public void turnOn(DeviceContext ctx) {
        throw new DeviceUnavailableException(ctx.deviceName(), REASON);
    }

    @Override
    public void turnOff(DeviceContext ctx) {
        throw new DeviceUnavailableException(ctx.deviceName(), REASON);
    }

    @Override
    public void applySetting(DeviceContext ctx, String key, Object value) {
        throw new DeviceUnavailableException(ctx.deviceName(), REASON);
    }
}
