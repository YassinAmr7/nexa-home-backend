package com.nexahome.factory;

import java.util.EnumSet;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.adapter.ThermaCoreSensorAdapter;
import com.nexahome.adapter.ThermaCoreThermostatAdapter;
import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.Vendor;
import com.nexahome.exception.UnsupportedDeviceException;
import com.nexahome.vendor.ThermaCoreProbe;
import com.nexahome.vendor.ThermaCoreUnit;

// ThermaCore makes climate units and temperature probes only
@Component
public class ThermaCoreFactory implements VendorDeviceFactory {
    @Override
    public Vendor vendor() {
        return Vendor.THERMACORE;
    }

    @Override
    public Set<DeviceKind> supportedKinds() {
        return EnumSet.of(DeviceKind.CLIMATE, DeviceKind.SENSOR);
    }

    @Override
    public ManagedDevice createLight(DeviceSpec spec) {
        throw new UnsupportedDeviceException(Vendor.THERMACORE, DeviceKind.LIGHT);
    }

    @Override
    public ManagedDevice createPlug(DeviceSpec spec) {
        throw new UnsupportedDeviceException(Vendor.THERMACORE, DeviceKind.POWER);
    }

    @Override
    public ManagedDevice createThermostat(DeviceSpec spec) {
        return new ThermaCoreThermostatAdapter(spec, new ThermaCoreUnit(spec.serial("TC")));
    }

    @Override
    public ManagedDevice createSensor(DeviceSpec spec) {
        return new ThermaCoreSensorAdapter(spec, new ThermaCoreProbe(spec.serial("TCP")));
    }
}
