package com.nexahome.factory;

import java.util.EnumSet;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.adapter.VoltHomeLightAdapter;
import com.nexahome.adapter.VoltHomePlugAdapter;
import com.nexahome.adapter.VoltHomeSensorAdapter;
import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.Vendor;
import com.nexahome.exception.UnsupportedDeviceException;
import com.nexahome.vendor.VoltHomeBulbApi;
import com.nexahome.vendor.VoltHomePlugApi;
import com.nexahome.vendor.VoltHomeSensorApi;

@Component
public class VoltHomeFactory implements VendorDeviceFactory {
    @Override
    public Vendor vendor() {
        return Vendor.VOLTHOME;
    }

    @Override
    public Set<DeviceKind> supportedKinds() {
        return EnumSet.of(DeviceKind.LIGHT, DeviceKind.POWER, DeviceKind.SENSOR);
    }

    @Override
    public ManagedDevice createLight(DeviceSpec spec) {
        VoltHomeBulbApi bulb = new VoltHomeBulbApi(spec.serial("VH"), milliwatts(spec.param("ratedWatts", 8)));
        return new VoltHomeLightAdapter(spec, bulb);
    }

    @Override
    public ManagedDevice createPlug(DeviceSpec spec) {
        VoltHomePlugApi plug = new VoltHomePlugApi(spec.serial("VH"), milliwatts(spec.param("loadWatts", 60)));
        return new VoltHomePlugAdapter(spec, plug);
    }

    @Override
    public ManagedDevice createThermostat(DeviceSpec spec) {
        throw new UnsupportedDeviceException(Vendor.VOLTHOME, DeviceKind.CLIMATE);
    }

    @Override
    public ManagedDevice createSensor(DeviceSpec spec) {
        return new VoltHomeSensorAdapter(spec, new VoltHomeSensorApi(spec.serial("VH")));
    }

    private static long milliwatts(double watts) {
        return Math.round(watts * 1000);
    }
}
