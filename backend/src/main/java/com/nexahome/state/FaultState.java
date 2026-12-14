package com.nexahome.state;

import com.nexahome.enums.DeviceStatus;
import com.nexahome.exception.DeviceUnavailableException;

// a broken device ignores turn on and settings but can still be turned off
public final class FaultState implements DeviceState {
    public static final FaultState INSTANCE = new FaultState();

    private FaultState() {
    }

    @Override
    public DeviceStatus status() {
        return DeviceStatus.FAULT;
    }

    @Override
    public boolean isReachable() {
        return true;
    }

    @Override
    public void turnOn(DeviceContext ctx) {
        throw new DeviceUnavailableException(ctx.deviceName(), ctx.statusMessage());
    }

    @Override
    public void turnOff(DeviceContext ctx) {
        ctx.powerOff();
        ctx.notifyChanged();
    }

    @Override
    public void applySetting(DeviceContext ctx, String key, Object value) {
        throw new DeviceUnavailableException(ctx.deviceName(), ctx.statusMessage());
    }
}
