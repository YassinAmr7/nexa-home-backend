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
public class EcoPolicy extends AbstractEnergyPolicy {
    private static final double SETPOINT = 26;
    private static final int MAX_BRIGHTNESS = 60;

    @Override
    public String getName() {
        return "ECO";
    }

    @Override
    public Optional<DeviceCommand> commandFor(ManagedDevice device) {
        if (!isUsable(device)) {
            return Optional.empty();
        }
        if (device.getKind() == DeviceKind.CLIMATE) {
            return Optional.of(new ApplySettingsCommand(device, Map.of("setpoint", SETPOINT)));
        }
        if (device.getKind() == DeviceKind.LIGHT && isOn(device) && brightnessOf(device) > MAX_BRIGHTNESS) {
            return Optional.of(new ApplySettingsCommand(device, Map.of("brightness", MAX_BRIGHTNESS)));
        }
        return Optional.empty();
    }

    private int brightnessOf(ManagedDevice device) {
        return device.getReadings().get("brightness") instanceof Number n ? n.intValue() : 0;
    }

    @Override
    public double estimateDailyKwh(Collection<ManagedDevice> devices) {
        return kwh(devices, DeviceKind.LIGHT, 4, 0.6)
                + kwh(devices, DeviceKind.CLIMATE, 8, 0.75)
                + kwh(devices, DeviceKind.POWER, 24, 0.9);
    }
}
