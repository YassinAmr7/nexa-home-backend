package com.nexahome.composite;

import java.util.Map;
import com.nexahome.command.DeviceCommand;
import com.nexahome.adapter.ManagedDevice;
import java.util.List;

/** Component: what a single device and a whole group can both do. */
public interface HomeComponent {
    String name();
    void turnOff(Map<String, DeviceCommand> batch);
    void turnOn(Map<String, DeviceCommand> batch);
    double powerWatts();
    List<ManagedDevice> devices();
}
