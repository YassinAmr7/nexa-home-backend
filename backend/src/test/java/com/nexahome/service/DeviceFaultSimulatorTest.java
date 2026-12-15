package com.nexahome.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceStatus;

@SpringBootTest
class DeviceFaultSimulatorTest {
    @Autowired DeviceRegistry devices;

    @Test
    void breaksOneDeviceAndRepairsItOnTheNextTick() {
        DeviceFaultSimulator simulator = new DeviceFaultSimulator(devices, true, 1.0);

        simulator.tick();
        long broken = devices.all().stream().filter(d -> isBroken(d)).count();
        simulator.tick();
        simulator.tick();

        assertThat(broken).isGreaterThanOrEqualTo(1);
        assertThat(devices.all().stream().filter(d -> isBroken(d)).count()).isLessThanOrEqualTo(broken);
    }

    @Test
    void doesNothingWhenTheChanceIsZero() {
        DeviceFaultSimulator simulator = new DeviceFaultSimulator(devices, true, 0.0);
        long before = devices.all().stream().filter(d -> isBroken(d)).count();

        simulator.tick();

        assertThat(devices.all().stream().filter(d -> isBroken(d)).count()).isEqualTo(before);
    }

    private boolean isBroken(ManagedDevice device) {
        return device.getStatus() == DeviceStatus.FAULT || device.getStatus() == DeviceStatus.OFFLINE;
    }
}
