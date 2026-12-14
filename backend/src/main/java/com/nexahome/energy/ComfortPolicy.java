package com.nexahome.energy;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.command.ApplySettingsCommand;
import com.nexahome.command.DeviceCommand;
import com.nexahome.enums.DeviceKind;

@Component
public class ComfortPolicy extends AbstractEnergyPolicy {
    private static final double SETPOINT = 22;

    @Override
    public String getName() {
        return "COMFORT";
    }

    @Override
    public Optional<DeviceCommand> commandFor(ManagedDevice device) {
        if (device.getKind() == DeviceKind.CLIMATE && isUsable(device)) {
            return Optional.of(new ApplySettingsCommand(device, Map.of("setpoint", SETPOINT)));
        }
        return Optional.empty();
    }

    @Override
    public double estimateDailyKwh(Collection<ManagedDevice> devices) {
        return kwh(devices, DeviceKind.LIGHT, 6, 1.0)
                + kwh(devices, DeviceKind.CLIMATE, 10, 1.0)
                + kwh(devices, DeviceKind.POWER, 24, 1.0);
    }
}
