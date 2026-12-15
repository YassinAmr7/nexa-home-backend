package com.nexahome.adapter;

import java.util.Map;

import com.nexahome.enums.DeviceKind;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.vendor.VoltHomeClient;

// Adapter: VoltHome bulb, brightness % -> dim 0.0-1.0
public class VoltHomeLightAdapter extends AbstractVoltHomeAdapter {
    public VoltHomeLightAdapter(DeviceSpec spec, VoltHomeClient client) {
        super(spec, DeviceKind.LIGHT, client);
        initStatusFromVendor();
    }

    @Override
    protected void vendorApplySetting(String key, Object value) {
        if (!"brightness".equals(key)) {
            throw unsupportedSetting(key);
        }
        int percent = toInt(key, value);
        if (percent < 0 || percent > 100) {
            throw new IllegalArgumentException("brightness must be 0-100");
        }
        if (percent == 0) {
            vendorTurnOff();
        } else {
            command("{\"cmd\":\"dim\",\"value\":" + (percent / 100.0) + "}");
        }
    }

    @Override
    protected Map<String, Object> vendorReadings() {
        return Map.of("brightness", (int) Math.round(status().dim() * 100));
    }

    @Override
    protected Map<String, String> vendorSnapshot() {
        return Map.of("brightness", Integer.toString((int) Math.round(status().dim() * 100)),
                "ratedWatts", Double.toString(client.getLoadMilliwatts() / 1000.0));
    }

    @Override
    protected void vendorRestore(Map<String, String> settings) {
        if (settings.containsKey("brightness")) {
            command("{\"cmd\":\"dim\",\"value\":" + (Integer.parseInt(settings.get("brightness")) / 100.0) + "}");
        }
    }
}
