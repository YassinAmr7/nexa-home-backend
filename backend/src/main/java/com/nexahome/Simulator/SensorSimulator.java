
package com.nexahome.simulator;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.dto.SensorReading;
import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.observer.SensorHub;
import com.nexahome.service.DeviceRegistry;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SensorSimulator {

    private final DeviceRegistry devices;
    private final SensorHub hub;

    private final Random random = new Random();

    private final Map<String, Double> temps =
            new ConcurrentHashMap<>();

    public SensorSimulator(
            DeviceRegistry devices,
            SensorHub hub) {

        this.devices = devices;
        this.hub = hub;
    }

    @Scheduled(fixedRate = 5000)
    public void tick() {

        for (ManagedDevice d : devices.all()) {

            if (d.getKind() != DeviceKind.SENSOR || d.getStatus() != DeviceStatus.ONLINE) {
                continue;
            }

            // Temperature Simulation
            if (d.getReadings().containsKey("temperature")) {

                double t = temps.merge(
                        d.getId(),
                        24.0,
                        (old, init) -> old
                );

                t += (random.nextDouble() - 0.45);

                t = Math.max(18, Math.min(34, t));

                temps.put(d.getId(), t);

                d.injectReading("temperature", t);

                hub.notifyObservers(new SensorReading(
                        d.getHomeId(),
                        d.getId(),
                        d.getRoomId(),
                        "temperature",
                        t,
                        "C",
                        Instant.now()
                ));
            }

            // Motion Simulation
            if (d.getReadings().containsKey("motion")) {

                boolean motionDetected =
                        random.nextDouble() < 0.3;

                double motionValue =
                        motionDetected ? 1.0 : 0.0;

                d.injectReading("motion", motionValue);

                hub.notifyObservers(new SensorReading(
                        d.getHomeId(),
                        d.getId(),
                        d.getRoomId(),
                        "motion",
                        motionValue,
                        "boolean",
                        Instant.now()
                ));
            }
        }
    }
}