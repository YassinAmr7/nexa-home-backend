package com.nexahome.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.nexahome.enums.DeviceStatus;
import com.nexahome.exception.DeviceUnavailableException;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.vendor.LumaXBulbApi;
import com.nexahome.vendor.ThermaCoreUnit;
import com.nexahome.vendor.VoltHomeClient;

class AdapterTest {
    private static DeviceSpec spec(String id) {
        return new DeviceSpec(id, "home-1", "Device " + id, "room-1", Map.of());
    }

    @Test
    void voltHomePlugConvertsMilliwattsToWatts() {
        VoltHomeClient client = new VoltHomeClient("VH-1", VoltHomeClient.Model.PLUG, 150_000);
        SmartDevice plug = new VoltHomePlugAdapter(spec("p"), client);

        plug.turnOn();

        assertThat(client.readMeter()).isEqualTo(150_000);
        assertThat(plug.getCurrentPowerWatts()).isEqualTo(150.0);
        assertThat(plug.getStatus()).isEqualTo(DeviceStatus.ONLINE);

        plug.turnOff();
        assertThat(plug.getCurrentPowerWatts()).isEqualTo(0.5);
        assertThat(plug.getStatus()).isEqualTo(DeviceStatus.OFF);
    }

    @Test
    void voltHomeLightTranslatesPercentToDimFraction() {
        VoltHomeClient client = new VoltHomeClient("VH-2", VoltHomeClient.Model.BULB, 8_000);
        SmartDevice light = new VoltHomeLightAdapter(spec("l"), client);

        light.turnOn();
        light.applySetting("brightness", 60);

        assertThat(client.send("{\"cmd\":\"status\"}")).contains("\"dim\":0.60");
        assertThat(light.getReadings()).containsEntry("brightness", 60);
        assertThat(light.getCurrentPowerWatts()).isEqualTo(4.8);
    }

    @Test
    void thermaCoreConvertsTenthsOfADegree() {
        ThermaCoreUnit unit = new ThermaCoreUnit("TC-1");
        ThermaCoreThermostatAdapter ac = new ThermaCoreThermostatAdapter(spec("ac"), unit);

        ac.applySetting("setpoint", 22.5);
        ac.injectReading("temperature", 27.0);

        assertThat(unit.getTargetCelsiusX10()).isEqualTo(225);
        assertThat(unit.pollTemp()).isEqualTo(270);
        assertThat(ac.getReadings()).containsEntry("setpoint", 22.5).containsEntry("temperature", 27.0);
    }

    @Test
    void lumaXBrightnessZeroMeansOffBecauseTheSdkOnlyAccepts1To100() {
        LumaXBulbApi bulb = new LumaXBulbApi("LX-1", 10f);
        SmartDevice light = new LumaXLightAdapter(spec("lx"), bulb);
        light.turnOn();

        light.applySetting("brightness", 0);

        assertThat(bulb.isLit()).isFalse();
        assertThat(light.getStatus()).isEqualTo(DeviceStatus.OFF);
    }

    @Test
    void unknownSettingIsRejected() {
        SmartDevice plug = new VoltHomePlugAdapter(spec("p2"),
                new VoltHomeClient("VH-3", VoltHomeClient.Model.PLUG, 60_000));
        assertThatThrownBy(() -> plug.applySetting("brightness", 50)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void faultyDeviceRefusesTurnOnUntilReconnected() {
        ThermaCoreThermostatAdapter ac = new ThermaCoreThermostatAdapter(spec("ac2"), new ThermaCoreUnit("TC-2"));
        ac.reportFault("compressor not responding");

        assertThatThrownBy(ac::turnOn).isInstanceOf(DeviceUnavailableException.class)
                .hasMessageContaining("needs attention");

        ac.reconnect();
        ac.turnOn();
        assertThat(ac.getStatus()).isEqualTo(DeviceStatus.ONLINE);
    }

    @Test
    void offlineDeviceIsUnreachable() {
        SmartDevice plug = new VoltHomePlugAdapter(spec("p3"),
                new VoltHomeClient("VH-4", VoltHomeClient.Model.PLUG, 60_000));
        ((VoltHomePlugAdapter) plug).goOffline();

        assertThatThrownBy(plug::turnOff).hasMessageContaining("unreachable");
        assertThat(plug.getCurrentPowerWatts()).isZero();
    }

    @Test
    void snapshotAndRestoreRoundTrip() {
        ThermaCoreThermostatAdapter original = new ThermaCoreThermostatAdapter(spec("ac3"), new ThermaCoreUnit("TC-3"));
        original.turnOn();
        original.applySetting("setpoint", 21);

        ThermaCoreThermostatAdapter rebuilt = new ThermaCoreThermostatAdapter(spec("ac3"), new ThermaCoreUnit("TC-3"));
        rebuilt.restore(original.snapshotSettings(), original.getStatus(), original.getStatusMessage());

        assertThat(rebuilt.getStatus()).isEqualTo(DeviceStatus.ONLINE);
        assertThat(rebuilt.getReadings()).containsEntry("setpoint", 21.0);
    }
}
