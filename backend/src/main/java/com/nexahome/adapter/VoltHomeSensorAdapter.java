package com.nexahome.adapter;

import java.util.Map;

import com.nexahome.enums.DeviceKind;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.vendor.VoltHomeClient;

// Adapter: VoltHome temperature/humidity sensor
public class VoltHomeSensorAdapter extends AbstractVoltHomeAdapter {
    public VoltHomeSensorAdapter(DeviceSpec spec, VoltHomeClient client) {
        super(spec, DeviceKind.SENSOR, client);
        initStatusFromVendor();
    }

    @Override
    protected void vendorApplySetting(String key, Object value) {
        throw unsupportedSetting(key);
    }

    @Override
    protected Map<String, Object> vendorReadings() {
        VoltHomeStatus s = status();
        return Map.of("temperature", round1(s.tempC()), "humidity", round1(s.humidity()));
    }

    @Override
    protected void vendorInject(String metric, double value) {
        switch (metric) {
            case "temperature" -> client.simulateEnvironment(value, null);
            case "humidity" -> client.simulateEnvironment(null, value);
            default -> super.vendorInject(metric, value);
        }
    }
}
