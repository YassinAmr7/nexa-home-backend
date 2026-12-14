package com.nexahome.energy;

import java.util.Collection;
import java.util.Map;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.DeviceStatus;

public abstract class AbstractEnergyPolicy implements EnergyPolicy {
    private static final double AIR_CONDITIONER_WATTS = 1100;

    // faulty and offline devices cannot take commands
    protected boolean isUsable(ManagedDevice device) {
        return device.getStatus() == DeviceStatus.ONLINE || device.getStatus() == DeviceStatus.OFF;
    }

    protected boolean isOn(ManagedDevice device) {
        return device.getStatus() == DeviceStatus.ONLINE;
    }

    // kWh per day for the devices of one kind, running hoursPerDay at a share of their rated load.
    // Rated watts are used (not the current draw) so the estimate does not depend on what is switched on now
    protected double kwh(Collection<ManagedDevice> devices, DeviceKind kind, double hoursPerDay, double loadShare) {
        double watts = devices.stream()
                .filter(d -> d.getKind() == kind && isUsable(d))
                .mapToDouble(this::ratedWatts)
                .sum();
        return watts * hoursPerDay * loadShare / 1000.0;
    }

    private double ratedWatts(ManagedDevice device) {
        Map<String, String> settings = device.snapshotSettings();
        String rated = settings.getOrDefault("ratedWatts", settings.get("loadWatts"));
        if (rated != null) {
            return Double.parseDouble(rated);
        }
        return device.getKind() == DeviceKind.CLIMATE ? AIR_CONDITIONER_WATTS : 0;
    }
}
