package com.nexahome.composite;

import java.util.Map;
import com.nexahome.command.DeviceCommand;
import com.nexahome.adapter.ManagedDevice;
import java.util.List;

/** Component: what a single device and a whole group can both do. */
public interface HomeComponent {
    String name();
    /** Adds an off command (by device id) for every light and AC inside. */
    void turnOff(Map<String, DeviceCommand> batch);
    double powerWatts();
    List<ManagedDevice> devices();
}
