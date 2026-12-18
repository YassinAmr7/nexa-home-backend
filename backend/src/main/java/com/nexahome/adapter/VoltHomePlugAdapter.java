package com.nexahome.adapter;

import java.util.Map;

import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.Vendor;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.vendor.VoltHomePlugApi;

// Adapter: VoltHomePlugApi -> SmartDevice (milliwatts -> watts)
public class VoltHomePlugAdapter extends AbstractDeviceAdapter {
    private final VoltHomePlugApi plug;

    public VoltHomePlugAdapter(DeviceSpec spec, VoltHomePlugApi plug) {
        super(spec, Vendor.VOLTHOME, DeviceKind.POWER);
        this.plug = plug;
        initStatusFromVendor();
    }

    @Override
    protected void vendorTurnOn() {
        plug.closeRelay();
    }

    @Override
    protected void vendorTurnOff() {
        plug.openRelay();
    }

    @Override
    protected boolean isVendorOn() {
        return plug.isRelayClosed();
    }

    @Override
    protected void vendorApplySetting(String key, Object value) {
        throw unsupportedSetting(key);
    }

    @Override
    protected Map<String, Object> vendorReadings() {
        return Map.of();
    }

    @Override
    protected double vendorPowerWatts() {
        return plug.readMeter() / 1000.0;
    }

    @Override
    protected Map<String, String> vendorSnapshot() {
        return Map.of("loadWatts", Double.toString(plug.getLoadMilliwatts() / 1000.0));
    }

    @Override
    protected void vendorRestore(Map<String, String> settings) {
    }
}
