package com.nexahome.adapter;

import java.util.Map;

import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.Vendor;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.vendor.LumaXMotionApi;

// Adapter: LumaXMotionApi -> SmartDevice (battery 0-255 -> %)
public class LumaXMotionSensorAdapter extends AbstractDeviceAdapter {
    private final LumaXMotionApi sensor;

    public LumaXMotionSensorAdapter(DeviceSpec spec, LumaXMotionApi sensor) {
        super(spec, Vendor.LUMAX, DeviceKind.SENSOR);
        this.sensor = sensor;
        initStatusFromVendor();
    }

    @Override
    protected void vendorTurnOn() {
        sensor.arm();
    }

    @Override
    protected void vendorTurnOff() {
        sensor.disarm();
    }

    @Override
    protected boolean isVendorOn() {
        return sensor.isArmed();
    }

    @Override
    protected void vendorApplySetting(String key, Object value) {
        throw unsupportedSetting(key);
    }

    @Override
    protected Map<String, Object> vendorReadings() {
        return Map.of("motion", sensor.motionDetected(), "battery", batteryPercent());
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
        switch (metric) {
            case "motion" -> sensor.simulateMotion(value > 0);
            case "battery" -> sensor.simulateBatteryByte((int) Math.round(value * 255 / 100));
            default -> super.vendorInject(metric, value);
        }
    }

    private int batteryPercent() {
        return (int) Math.round(sensor.getBatteryByte() * 100.0 / 255);
    }
}
