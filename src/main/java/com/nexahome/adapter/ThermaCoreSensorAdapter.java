package com.nexahome.adapter;

import java.util.Map;

import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.Vendor;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.vendor.ThermaCoreProbe;

// Adapter: ThermaCoreProbe
public class ThermaCoreSensorAdapter extends AbstractDeviceAdapter {
    private final ThermaCoreProbe probe;

    public ThermaCoreSensorAdapter(DeviceSpec spec, ThermaCoreProbe probe) {
        super(spec, Vendor.THERMACORE, DeviceKind.SENSOR);
        this.probe = probe;
        initStatusFromVendor();
    }

    @Override
    protected void vendorTurnOn() {
        probe.wake();
    }

    @Override
    protected void vendorTurnOff() {
        probe.sleep();
    }

    @Override
    protected boolean isVendorOn() {
        return probe.isAwake();
    }

    @Override
    protected void vendorApplySetting(String key, Object value) {
        throw unsupportedSetting(key);
    }

    @Override
    protected Map<String, Object> vendorReadings() {
        return Map.of("temperature", probe.pollTemp() / 10.0);
    }

    @Override
    protected double vendorPowerWatts() {
        return 0.0;
    }

    @Override
    protected Map<String, String> vendorSnapshot() {
        return Map.of();
    }

    @Override
    protected void vendorRestore(Map<String, String> settings) {
    }

    @Override
    protected void vendorInject(String metric, double value) {
        if ("temperature".equals(metric)) {
            probe.simulateAmbientX10((int) Math.round(value * 10));
        } else {
            super.vendorInject(metric, value);
        }
    }
}
