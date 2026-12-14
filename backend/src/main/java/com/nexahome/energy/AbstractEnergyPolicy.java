package com.nexahome.energy;

import java.util.Collection;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.DeviceStatus;

public abstract class AbstractEnergyPolicy implements EnergyPolicy {

    // faulty and offline devices cannot take commands
    protected boolean isUsable(ManagedDevice device) {
        return device.getStatus() == DeviceStatus.ONLINE || device.getStatus() == DeviceStatus.OFF;
    }

    protected boolean isOn(ManagedDevice device) {
        return device.getStatus() == DeviceStatus.ONLINE;
    }

    // kWh per day for the devices of one kind that are on now, running hoursPerDay at a share of their load
    protected double kwh(Collection<ManagedDevice> devices, DeviceKind kind, double hoursPerDay, double loadShare) {
        double watts = devices.stream()
                .filter(d -> d.getKind() == kind && isOn(d))
                .mapToDouble(ManagedDevice::getCurrentPowerWatts)
                .sum();
        return watts * hoursPerDay * loadShare / 1000.0;
    }
}
