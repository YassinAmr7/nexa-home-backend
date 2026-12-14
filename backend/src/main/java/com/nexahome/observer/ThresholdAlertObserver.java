package com.nexahome.observer;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.nexahome.dto.SensorReading;
import com.nexahome.enums.AlertSeverity;
import com.nexahome.service.AlertService;
import com.nexahome.service.DeviceRegistry;

@Component
public class ThresholdAlertObserver implements SensorObserver {
    private final AlertService alerts;
    private final DeviceRegistry devices;
    private final double maxPowerWatts;
    private final double minBatteryPercent;
    private final Set<String> active = ConcurrentHashMap.newKeySet();

    public ThresholdAlertObserver(AlertService alerts, DeviceRegistry devices, SensorHub hub,
                                  @Value("${nexa.alerts.max-power-watts:1500}") double maxPowerWatts,
                                  @Value("${nexa.alerts.min-battery-percent:15}") double minBatteryPercent) {
        this.alerts = alerts;
        this.devices = devices;
        this.maxPowerWatts = maxPowerWatts;
        this.minBatteryPercent = minBatteryPercent;
        hub.attach(this);
    }

    @Override
    public void onReading(SensorReading reading) {
        switch (reading.metric()) {
            case "powerW" -> check(reading, reading.value() > maxPowerWatts, AlertSeverity.WARNING,
                    "is using %.0f W".formatted(reading.value()));
            case "battery" -> check(reading, reading.value() < minBatteryPercent, AlertSeverity.WARNING,
                    "battery is low (%.0f%%)".formatted(reading.value()));
            default -> { }
        }
    }

    // one alert when a value crosses its limit, not one per reading while it stays there
    private void check(SensorReading reading, boolean breached, AlertSeverity severity, String text) {
        String key = reading.deviceId() + ":" + reading.metric();
        if (!breached) {
            active.remove(key);
        } else if (active.add(key)) {
            String name = devices.find(reading.deviceId()).map(d -> d.getName()).orElse(reading.deviceId());
            alerts.raise(reading.homeId(), reading.deviceId(), severity, name + " " + text);
        }
    }
}
