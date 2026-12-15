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
import com.nexahome.vendor.VoltHomeClient;

// VoltHome makes lights, plugs and sensors (no climate)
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
        VoltHomeClient client = new VoltHomeClient(spec.serial("VH"), VoltHomeClient.Model.BULB,
                milliwatts(spec.param("ratedWatts", 8)));
        return new VoltHomeLightAdapter(spec, client);
    }

    @Override
    public ManagedDevice createPlug(DeviceSpec spec) {
        VoltHomeClient client = new VoltHomeClient(spec.serial("VH"), VoltHomeClient.Model.PLUG,
                milliwatts(spec.param("loadWatts", 60)));
        return new VoltHomePlugAdapter(spec, client);
    }

    @Override
    public ManagedDevice createThermostat(DeviceSpec spec) {
        throw new UnsupportedDeviceException(Vendor.VOLTHOME, DeviceKind.CLIMATE);
    }

    @Override
    public ManagedDevice createSensor(DeviceSpec spec) {
        return new VoltHomeSensorAdapter(spec, new VoltHomeClient(spec.serial("VH"), VoltHomeClient.Model.ENV_SENSOR, 0));
    }

    private static long milliwatts(double watts) {
        return Math.round(watts * 1000);
    }
}
