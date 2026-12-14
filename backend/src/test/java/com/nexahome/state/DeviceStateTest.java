package com.nexahome.state;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.exception.DeviceUnavailableException;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.factory.LumaXFactory;

class DeviceStateTest {
    private ManagedDevice light;
    private final List<DeviceStatus> pushed = new ArrayList<>();

    @BeforeEach
    void setUp() {
        light = new LumaXFactory().createLight(new DeviceSpec("dev-1", "home-1", "Test Light", "room-1", Map.of()));
        light.setChangeListener(d -> pushed.add(d.getStatus()));
    }

    @Test
    void newLightStartsOffAndTurnsOnline() {
        assertThat(light.getStatus()).isEqualTo(DeviceStatus.OFF);
        light.turnOn();
        assertThat(light.getStatus()).isEqualTo(DeviceStatus.ONLINE);
        light.turnOff();
        assertThat(light.getStatus()).isEqualTo(DeviceStatus.OFF);
    }

    @Test
    void faultStateBlocksTurnOnAndSettingsAndSaysNeedsAttention() {
        light.reportFault("driver burnt");

        assertThat(light.getStatus()).isEqualTo(DeviceStatus.FAULT);
        assertThat(light.getStatusMessage()).contains("needs attention").contains("driver burnt");
        assertThatThrownBy(light::turnOn).isInstanceOf(DeviceUnavailableException.class)
                .hasMessageContaining("needs attention");
        assertThatThrownBy(() -> light.applySetting("brightness", 50))
                .isInstanceOf(DeviceUnavailableException.class);
        assertThat(light.getStatus()).isEqualTo(DeviceStatus.FAULT);
    }

    @Test
    void faultStateStillAllowsTurningOffForSafety() {
        light.turnOn();
        light.reportFault("overheating");
        light.turnOff();

        assertThat(light.getStatus()).isEqualTo(DeviceStatus.FAULT);
        assertThat(light.getReadings().get("on")).isEqualTo(false);
    }

    @Test
    void offlineStateRejectsEverythingAndDrawsNoPower() {
        light.turnOn();
        light.goOffline();

        assertThat(light.getStatus()).isEqualTo(DeviceStatus.OFFLINE);
        assertThat(light.getStatusMessage()).isEqualTo("unreachable");
        assertThat(light.getReadings()).isEmpty();
        assertThat(light.getCurrentPowerWatts()).isZero();
        assertThatThrownBy(light::turnOn).isInstanceOf(DeviceUnavailableException.class)
                .hasMessageContaining("unreachable");
        assertThatThrownBy(light::turnOff).isInstanceOf(DeviceUnavailableException.class);
    }

    @Test
    void reconnectFromOfflineGoesBackToOnlineOrOffByPower() {
        light.turnOn();
        light.goOffline();
        light.reconnect();
        assertThat(light.getStatus()).isEqualTo(DeviceStatus.ONLINE);

        light.turnOff();
        light.goOffline();
        light.reconnect();
        assertThat(light.getStatus()).isEqualTo(DeviceStatus.OFF);
        assertThat(light.getStatusMessage()).isEmpty();
    }

    @Test
    void reconnectClearsAFault() {
        light.reportFault("flicker");
        light.reconnect();

        assertThat(light.getStatus()).isEqualTo(DeviceStatus.OFF);
        light.turnOn();
        assertThat(light.getStatus()).isEqualTo(DeviceStatus.ONLINE);
    }

    @Test
    void brightnessZeroSwitchesTheLightOff() {
        light.turnOn();
        light.applySetting("brightness", 0);
        assertThat(light.getStatus()).isEqualTo(DeviceStatus.OFF);

        light.turnOn();
        assertThat(light.getStatus()).isEqualTo(DeviceStatus.ONLINE);
    }

    @Test
    void everyTransitionIsPushedToListeners() {
        light.turnOn();
        light.reportFault("x");
        light.reconnect();

        assertThat(pushed).containsExactly(DeviceStatus.ONLINE, DeviceStatus.FAULT, DeviceStatus.ONLINE);
    }

    @Test
    void savedFaultIsRestoredWithItsMessage() {
        light.restore(Map.of("on", "false"), DeviceStatus.FAULT, "needs attention: saved");

        assertThat(light.getStatus()).isEqualTo(DeviceStatus.FAULT);
        assertThat(light.getStatusMessage()).isEqualTo("needs attention: saved");
        assertThatThrownBy(light::turnOn).isInstanceOf(DeviceUnavailableException.class);
    }
}
