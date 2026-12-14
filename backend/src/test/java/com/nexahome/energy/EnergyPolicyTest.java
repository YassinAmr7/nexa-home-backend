package com.nexahome.energy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.factory.LumaXFactory;
import com.nexahome.factory.ThermaCoreFactory;
import com.nexahome.factory.VoltHomeFactory;

class EnergyPolicyTest {
    private final EnergyPolicy comfort = new ComfortPolicy();
    private final EnergyPolicy eco = new EcoPolicy();
    private final EnergyPolicy away = new AwayPolicy();

    private ManagedDevice light;
    private ManagedDevice thermostat;
    private ManagedDevice fridge;
    private ManagedDevice tv;

    @BeforeEach
    void setUp() {
        light = new LumaXFactory().createLight(spec("light-1", "Lamp"));
        thermostat = new ThermaCoreFactory().createThermostat(spec("ac-1", "AC"));
        fridge = new VoltHomeFactory().createPlug(spec("plug-1", "Fridge Plug"));
        tv = new VoltHomeFactory().createPlug(spec("plug-2", "TV Plug"));
        List.of(light, thermostat, fridge, tv).forEach(ManagedDevice::turnOn);
        light.applySetting("brightness", 100);
    }

    @Test
    void ecoSetsAHigherSetpointThanComfort() {
        comfort.commandFor(thermostat).orElseThrow().execute();
        double comfortSetpoint = (double) thermostat.getReadings().get("setpoint");

        eco.commandFor(thermostat).orElseThrow().execute();
        double ecoSetpoint = (double) thermostat.getReadings().get("setpoint");

        assertThat(ecoSetpoint).isGreaterThan(comfortSetpoint);
    }

    @Test
    void ecoLimitsLightBrightness() {
        eco.commandFor(light).orElseThrow().execute();

        assertThat(((Number) light.getReadings().get("brightness")).intValue()).isEqualTo(60);
    }

    @Test
    void ecoNeverRaisesALightThatIsAlreadyDimmer() {
        light.applySetting("brightness", 20);

        assertThat(eco.commandFor(light)).isEmpty();
        assertThat(((Number) light.getReadings().get("brightness")).intValue()).isEqualTo(20);
    }

    @Test
    void awayStillSavesAfterEverythingIsSwitchedOff() {
        double before = comfort.estimateDailyKwh(List.of(light, thermostat, fridge, tv));
        List.of(light, thermostat, tv).forEach(ManagedDevice::turnOff);

        double after = comfort.estimateDailyKwh(List.of(light, thermostat, fridge, tv));

        assertThat(after).isPositive();
        assertThat(after - away.estimateDailyKwh(List.of(light, thermostat, fridge, tv))).isPositive();
        assertThat(before).isGreaterThanOrEqualTo(0);
    }

    @Test
    void comfortLeavesLightsAndPlugsAlone() {
        assertThat(comfort.commandFor(light)).isEmpty();
        assertThat(comfort.commandFor(tv)).isEmpty();
    }

    @Test
    void awayTurnsEverythingOffExceptTheFridge() {
        List.of(light, thermostat, fridge, tv)
                .forEach(device -> away.commandFor(device).ifPresent(command -> command.execute()));

        assertThat(light.getStatus()).isEqualTo(DeviceStatus.OFF);
        assertThat(thermostat.getStatus()).isEqualTo(DeviceStatus.OFF);
        assertThat(tv.getStatus()).isEqualTo(DeviceStatus.OFF);
        assertThat(fridge.getStatus()).isEqualTo(DeviceStatus.ONLINE);
    }

    @Test
    void faultyAndOfflineDevicesGetNoCommand() {
        thermostat.reportFault("compressor");
        light.goOffline();

        assertThat(eco.commandFor(thermostat)).isEmpty();
        assertThat(eco.commandFor(light)).isEmpty();
    }

    @Test
    void policiesAreOrderedByEstimatedConsumption() {
        List<ManagedDevice> devices = List.of(light, thermostat, fridge, tv);

        double comfortKwh = comfort.estimateDailyKwh(devices);
        double ecoKwh = eco.estimateDailyKwh(devices);
        double awayKwh = away.estimateDailyKwh(devices);

        assertThat(comfortKwh).isGreaterThan(ecoKwh);
        assertThat(ecoKwh).isGreaterThan(awayKwh);
        assertThat(awayKwh).isGreaterThan(0);
    }

    private static DeviceSpec spec(String id, String name) {
        return new DeviceSpec(id, "home-1", name, "room-1", Map.of());
    }
}
