package com.nexahome.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.DeviceStatus;

// Now and then breaks a device so the status and alert features can be seen working. Off unless enabled.
@Component
public class DeviceFaultSimulator {
    private final DeviceRegistry devices;
    private final boolean enabled;
    private final double faultChance;
    private final Random random = new Random();
    private final List<ManagedDevice> broken = new ArrayList<>();

    public DeviceFaultSimulator(DeviceRegistry devices,
                                @Value("${nexa.simulator.faults.enabled:false}") boolean enabled,
                                @Value("${nexa.simulator.faults.chance:0.2}") double faultChance) {
        this.devices = devices;
        this.enabled = enabled;
        this.faultChance = faultChance;
    }

    @Scheduled(initialDelayString = "${nexa.simulator.faults.interval-ms:60000}",
            fixedDelayString = "${nexa.simulator.faults.interval-ms:60000}")
    public void run() {
        if (enabled) {
            tick();
        }
    }

    // repairs what it broke last time, then may break one more healthy device
    public synchronized void tick() {
        broken.forEach(ManagedDevice::reconnect);
        broken.clear();
        if (random.nextDouble() >= faultChance) {
            return;
        }
        List<ManagedDevice> healthy = devices.all().stream()
                .filter(d -> d.getKind() != DeviceKind.SENSOR)
                .filter(d -> d.getStatus() == DeviceStatus.ONLINE || d.getStatus() == DeviceStatus.OFF)
                .toList();
        if (healthy.isEmpty()) {
            return;
        }
        ManagedDevice victim = healthy.get(random.nextInt(healthy.size()));
        if (random.nextBoolean()) {
            victim.reportFault("simulated failure");
        } else {
            victim.goOffline();
        }
        broken.add(victim);
    }
}
