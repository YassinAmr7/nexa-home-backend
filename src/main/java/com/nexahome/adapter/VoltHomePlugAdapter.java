package com.nexahome.adapter;

import java.util.Map;

import com.nexahome.enums.DeviceKind;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.vendor.VoltHomeClient;

// Adapter: VoltHome plug
public class VoltHomePlugAdapter extends AbstractVoltHomeAdapter {
    public VoltHomePlugAdapter(DeviceSpec spec, VoltHomeClient client) {
        super(spec, DeviceKind.POWER, client);
        initStatusFromVendor();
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
    protected Map<String, String> vendorSnapshot() {
        return Map.of("loadWatts", Double.toString(client.getLoadMilliwatts() / 1000.0));
    }
}
