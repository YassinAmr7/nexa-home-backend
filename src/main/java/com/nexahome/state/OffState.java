package com.nexahome.state;

import com.nexahome.enums.DeviceStatus;

public final class OffState implements DeviceState {
    public static final OffState INSTANCE = new OffState();

    private OffState() {
    }

    @Override
    public DeviceStatus status() {
        return DeviceStatus.OFF;
    }

    @Override
    public boolean isReachable() {
        return true;
    }

    @Override
    public void turnOn(DeviceContext ctx) {
        ctx.powerOn();
        ctx.transitionTo(OnlineState.INSTANCE, "");
    }

    @Override
    public void turnOff(DeviceContext ctx) {
        ctx.powerOff();
        ctx.transitionTo(this, "");
    }

    @Override
    public void applySetting(DeviceContext ctx, String key, Object value) {
        ctx.applyVendorSetting(key, value);
        ctx.transitionTo(DeviceState.forPower(ctx.isPoweredOn()), "");
    }
}
