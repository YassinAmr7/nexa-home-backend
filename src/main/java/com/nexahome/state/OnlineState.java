package com.nexahome.state;

import com.nexahome.enums.DeviceStatus;

public final class OnlineState implements DeviceState {
    public static final OnlineState INSTANCE = new OnlineState();

    private OnlineState() {
    }

    @Override
    public DeviceStatus status() {
        return DeviceStatus.ONLINE;
    }

    @Override
    public boolean isReachable() {
        return true;
    }

    @Override
    public void turnOn(DeviceContext ctx) {
        ctx.powerOn();
        ctx.transitionTo(this, "");
    }

    @Override
    public void turnOff(DeviceContext ctx) {
        ctx.powerOff();
        ctx.transitionTo(OffState.INSTANCE, "");
    }

    @Override
    public void applySetting(DeviceContext ctx, String key, Object value) {
        ctx.applyVendorSetting(key, value);
        // some settings switch the device on or off (e.g. brightness 0)
        ctx.transitionTo(DeviceState.forPower(ctx.isPoweredOn()), "");
    }
}
