package com.nexahome.factory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.nexahome.adapter.LumaXLightAdapter;
import com.nexahome.adapter.LumaXMotionSensorAdapter;
import com.nexahome.adapter.ThermaCoreSensorAdapter;
import com.nexahome.adapter.ThermaCoreThermostatAdapter;
import com.nexahome.adapter.VoltHomeLightAdapter;
import com.nexahome.adapter.VoltHomePlugAdapter;
import com.nexahome.adapter.VoltHomeSensorAdapter;
import com.nexahome.enums.DeviceKind;
import com.nexahome.exception.UnsupportedDeviceException;

class VendorDeviceFactoryTest {
    private final DeviceSpec spec = new DeviceSpec("dev-test-1", "home-1", "Test", "room-1", Map.of());

    @Test
    void lumaXBuildsLumaXAdapters() {
        LumaXFactory f = new LumaXFactory();
        assertThat(f.createLight(spec)).isInstanceOf(LumaXLightAdapter.class);
        assertThat(f.createSensor(spec)).isInstanceOf(LumaXMotionSensorAdapter.class);
        assertThatThrownBy(() -> f.createPlug(spec)).isInstanceOf(UnsupportedDeviceException.class);
        assertThatThrownBy(() -> f.createThermostat(spec)).isInstanceOf(UnsupportedDeviceException.class);
    }

    @Test
    void voltHomeBuildsVoltHomeAdapters() {
        VoltHomeFactory f = new VoltHomeFactory();
        assertThat(f.createLight(spec)).isInstanceOf(VoltHomeLightAdapter.class);
        assertThat(f.createPlug(spec)).isInstanceOf(VoltHomePlugAdapter.class);
        assertThat(f.createSensor(spec)).isInstanceOf(VoltHomeSensorAdapter.class);
        assertThatThrownBy(() -> f.createThermostat(spec)).isInstanceOf(UnsupportedDeviceException.class);
    }

    @Test
    void thermaCoreBuildsThermaCoreAdapters() {
        ThermaCoreFactory f = new ThermaCoreFactory();
        assertThat(f.createThermostat(spec)).isInstanceOf(ThermaCoreThermostatAdapter.class);
        assertThat(f.createSensor(spec)).isInstanceOf(ThermaCoreSensorAdapter.class);
        assertThatThrownBy(() -> f.createLight(spec)).isInstanceOf(UnsupportedDeviceException.class);
        assertThatThrownBy(() -> f.createPlug(spec)).isInstanceOf(UnsupportedDeviceException.class);
    }

    @Test
    void supportedKindsMatchWhatEachFactoryCanActuallyBuild() {
        for (VendorDeviceFactory f : List.of(new LumaXFactory(), new VoltHomeFactory(), new ThermaCoreFactory())) {
            for (DeviceKind kind : DeviceKind.values()) {
                boolean builds;
                try {
                    var device = f.create(kind, spec);
                    builds = true;
                    assertThat(device.getKind()).isEqualTo(kind);
                    assertThat(device.getVendor()).isEqualTo(f.vendor().name());
                } catch (UnsupportedDeviceException e) {
                    builds = false;
                }
                assertThat(builds).as(f.vendor() + " " + kind).isEqualTo(f.supportedKinds().contains(kind));
            }
        }
    }
}
