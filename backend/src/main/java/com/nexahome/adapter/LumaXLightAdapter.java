package com.nexahome.adapter;

import java.util.Map;

import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.Vendor;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.vendor.LumaXBulbApi;

// Adapter: LumaXBulbApi -> SmartDevice
public class LumaXLightAdapter extends AbstractDeviceAdapter {
    private final LumaXBulbApi bulb;

    public LumaXLightAdapter(DeviceSpec spec, LumaXBulbApi bulb) {
        super(spec, Vendor.LUMAX, DeviceKind.LIGHT);
        this.bulb = bulb;
        initStatusFromVendor();
    }

    @Override
    protected void vendorTurnOn() {
        bulb.powerOn();
    }

    @Override
    protected void vendorTurnOff() {
        bulb.powerOff();
    }

    @Override
    protected boolean isVendorOn() {
        return bulb.isLit();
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
        // LumaX only accepts 1-100, so 0 means off
        if (percent == 0) {
            bulb.powerOff();
        } else {
            bulb.setLevelPercent(percent);
        }
    }

    @Override
    protected Map<String, Object> vendorReadings() {
        return Map.of("brightness", bulb.getLevelPercent());
    }

    @Override
    protected double vendorPowerWatts() {
        return bulb.getLoadWatts();
    }

    @Override
    protected Map<String, String> vendorSnapshot() {
        return Map.of("brightness", Integer.toString(bulb.getLevelPercent()),
                "ratedWatts", Float.toString(bulb.getRatedWatts()));
    }

    @Override
    protected void vendorRestore(Map<String, String> settings) {
        if (settings.containsKey("brightness")) {
            bulb.setLevelPercent(Integer.parseInt(settings.get("brightness")));
        }
    }
}
