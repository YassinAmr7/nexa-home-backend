package com.nexahome.factory;

import java.util.EnumSet;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.nexahome.adapter.LumaXLightAdapter;
import com.nexahome.adapter.LumaXMotionSensorAdapter;
import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.Vendor;
import com.nexahome.exception.UnsupportedDeviceException;
import com.nexahome.vendor.LumaXBulbApi;
import com.nexahome.vendor.LumaXMotionApi;

// LumaX makes lights and motion sensors only
@Component
public class LumaXFactory implements VendorDeviceFactory {
    @Override
    public Vendor vendor() {
        return Vendor.LUMAX;
    }

    @Override
    public Set<DeviceKind> supportedKinds() {
        return EnumSet.of(DeviceKind.LIGHT, DeviceKind.SENSOR);
    }

    @Override
    public ManagedDevice createLight(DeviceSpec spec) {
        LumaXBulbApi bulb = new LumaXBulbApi(spec.serial("LX"), (float) spec.param("ratedWatts", 9));
        return new LumaXLightAdapter(spec, bulb);
    }

    @Override
    public ManagedDevice createPlug(DeviceSpec spec) {
        throw new UnsupportedDeviceException(Vendor.LUMAX, DeviceKind.POWER);
    }

    @Override
    public ManagedDevice createThermostat(DeviceSpec spec) {
        throw new UnsupportedDeviceException(Vendor.LUMAX, DeviceKind.CLIMATE);
    }

    @Override
    public ManagedDevice createSensor(DeviceSpec spec) {
        return new LumaXMotionSensorAdapter(spec, new LumaXMotionApi(spec.serial("LXM")));
    }
}
