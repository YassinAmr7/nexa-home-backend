package com.nexahome.adapter;

import java.util.Map;

import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.Vendor;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.vendor.VoltHomeBulbApi;

// Adapter: VoltHomeBulbApi -> SmartDevice (brightness % -> 0.0-1.0, milliwatts -> watts)
public class VoltHomeLightAdapter extends AbstractDeviceAdapter {
    private final VoltHomeBulbApi bulb;

    public VoltHomeLightAdapter(DeviceSpec spec, VoltHomeBulbApi bulb) {
        super(spec, Vendor.VOLTHOME, DeviceKind.LIGHT);
        this.bulb = bulb;
        initStatusFromVendor();
    }

    @Override
    protected void vendorTurnOn() {
        bulb.switchOn();
    }

    @Override
    protected void vendorTurnOff() {
        bulb.switchOff();
    }

    @Override
    protected boolean isVendorOn() {
        return bulb.isOn();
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
            bulb.switchOff();
        } else {
            bulb.setDim(percent / 100.0);
        }
    }

    @Override
    protected Map<String, Object> vendorReadings() {
        return Map.of("brightness", brightnessPercent());
    }

    @Override
    protected double vendorPowerWatts() {
        return bulb.readMeter() / 1000.0;
    }

    @Override
    protected Map<String, String> vendorSnapshot() {
        return Map.of("brightness", Integer.toString(brightnessPercent()),
                "ratedWatts", Double.toString(bulb.getRatedMilliwatts() / 1000.0));
    }

    @Override
    protected void vendorRestore(Map<String, String> settings) {
        if (settings.containsKey("brightness")) {
            bulb.setDim(Integer.parseInt(settings.get("brightness")) / 100.0);
        }
    }

    private int brightnessPercent() {
        return (int) Math.round(bulb.getDim() * 100);
    }
}
