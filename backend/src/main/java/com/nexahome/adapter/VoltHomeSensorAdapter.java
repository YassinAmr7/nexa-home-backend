package com.nexahome.adapter;

import java.util.Map;

import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.Vendor;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.vendor.VoltHomeSensorApi;

// Adapter: VoltHomeSensorApi -> SmartDevice (temperature and humidity)
public class VoltHomeSensorAdapter extends AbstractDeviceAdapter {
    private final VoltHomeSensorApi sensor;

    public VoltHomeSensorAdapter(DeviceSpec spec, VoltHomeSensorApi sensor) {
        super(spec, Vendor.VOLTHOME, DeviceKind.SENSOR);
        this.sensor = sensor;
        initStatusFromVendor();
    }

    @Override
    protected void vendorTurnOn() {
        sensor.start();
    }

    @Override
    protected void vendorTurnOff() {
        sensor.stop();
    }

    @Override
    protected boolean isVendorOn() {
        return sensor.isRunning();
    }

    @Override
    protected void vendorApplySetting(String key, Object value) {
        throw unsupportedSetting(key);
    }

    @Override
    protected Map<String, Object> vendorReadings() {
        return Map.of("temperature", round1(sensor.getTempC()), "humidity", round1(sensor.getHumidity()));
    }

    @Override
    protected double vendorPowerWatts() {
        return sensor.readMeter() / 1000.0;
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
            case "temperature" -> sensor.simulateTempC(value);
            case "humidity" -> sensor.simulateHumidity(value);
            default -> super.vendorInject(metric, value);
        }
    }
}
