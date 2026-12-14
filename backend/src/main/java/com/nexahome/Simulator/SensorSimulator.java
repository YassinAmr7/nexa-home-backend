
package com.nexahome.simulator;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.dto.SensorReading;
import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.exception.DeviceUnavailableException;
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

    private static final Map<String, String> UNITS = Map.of(
            "temperature", "C", "humidity", "%", "motion", "boolean", "battery", "%");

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

            // Power Readings
            if (d.getKind() != DeviceKind.SENSOR && d.getStatus() != DeviceStatus.OFFLINE) {
                publish(d, "powerW", d.getCurrentPowerWatts(), "W");
            }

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

    // Sets a value by hand, so a demo does not have to wait for the random one
    public void force(ManagedDevice d, String metric, double value) {
        if (!UNITS.containsKey(metric)) {
            throw new IllegalArgumentException("metric must be one of " + UNITS.keySet().stream().sorted().toList());
        }
        double min = metric.equals("temperature") ? -20 : 0;
        double max = metric.equals("temperature") ? 60 : metric.equals("motion") ? 1 : 100;
        if (!(value >= min && value <= max)) {
            throw new IllegalArgumentException(metric + " must be between " + min + " and " + max);
        }
        boolean silent = d.getStatus() == DeviceStatus.OFFLINE || d.getStatus() == DeviceStatus.FAULT
                || (d.getKind() == DeviceKind.SENSOR && d.getStatus() != DeviceStatus.ONLINE);
        if (silent) {
            throw new DeviceUnavailableException(d.getName(), "no readings while it is " + d.getStatus());
        }
        d.injectReading(metric, value);
        if (metric.equals("temperature")) {
            temps.put(d.getId(), value);
        }
        publish(d, metric, value, UNITS.get(metric));
    }

    private void publish(ManagedDevice d, String metric, double value, String unit) {
        hub.notifyObservers(new SensorReading(
                d.getHomeId(), d.getId(), d.getRoomId(), metric, value, unit, Instant.now()));
    }
}
