package com.nexahome.factory;

import java.util.Set;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.Vendor;

// Abstract Factory - one implementation per vendor
public interface VendorDeviceFactory {
    Vendor vendor();

    Set<DeviceKind> supportedKinds();

    ManagedDevice createLight(DeviceSpec spec);

    ManagedDevice createPlug(DeviceSpec spec);

    ManagedDevice createThermostat(DeviceSpec spec);

    ManagedDevice createSensor(DeviceSpec spec);

    default ManagedDevice create(DeviceKind kind, DeviceSpec spec) {
        return switch (kind) {
            case LIGHT -> createLight(spec);
            case POWER -> createPlug(spec);
            case CLIMATE -> createThermostat(spec);
            case SENSOR -> createSensor(spec);
        };
    }
}
