package com.nexahome.energy;

import java.util.Collection;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.command.DeviceCommand;
import com.nexahome.command.TurnOffCommand;
import com.nexahome.enums.DeviceKind;

@Component
public class AwayPolicy extends AbstractEnergyPolicy {

    @Override
    public String getName() {
        return "AWAY";
    }

    @Override
    public Optional<DeviceCommand> commandFor(ManagedDevice device) {
        if (isSwitchedOffWhenAway(device) && isUsable(device) && isOn(device)) {
            return Optional.of(new TurnOffCommand(device));
        }
        return Optional.empty();
    }

    @Override
    public double estimateDailyKwh(Collection<ManagedDevice> devices) {
        return kwh(devices.stream().filter(this::isFridge).toList(), DeviceKind.POWER, 24, 1.0);
    }

    private boolean isSwitchedOffWhenAway(ManagedDevice device) {
        return switch (device.getKind()) {
            case LIGHT, CLIMATE -> true;
            case POWER -> !isFridge(device);
            case SENSOR -> false;
        };
    }

    private boolean isFridge(ManagedDevice device) {
        return device.getKind() == DeviceKind.POWER && device.getName().toLowerCase().contains("fridge");
    }
}
