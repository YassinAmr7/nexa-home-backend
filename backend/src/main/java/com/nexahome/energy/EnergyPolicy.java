package com.nexahome.energy;

import java.util.Collection;
import java.util.Optional;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.command.DeviceCommand;

// Strategy pattern: each policy is an interchangeable way to save energy
public interface EnergyPolicy {
    String getName();

    Optional<DeviceCommand> commandFor(ManagedDevice device);

    double estimateDailyKwh(Collection<ManagedDevice> devices);
}
