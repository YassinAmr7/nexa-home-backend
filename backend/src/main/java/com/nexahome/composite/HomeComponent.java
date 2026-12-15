package com.nexahome.composite;

import com.nexahome.adapter.ManagedDevice;
import java.util.List;

/** Component: what a single device and a whole group (home, floor, room, group) can both do. */
public interface HomeComponent {
    enum Type { HOME, FLOOR, ROOM, GROUP, DEVICE }

    String id();

    Type type();

    String name();

    /** Switch everything inside off. Unreachable devices are skipped. */
    void turnOff();

    /** Switch everything inside on. Faulty and unreachable devices are skipped. */
    void turnOn();

    double powerWatts();

    /** Every device inside, however deep. */
    List<ManagedDevice> devices();

    /** Direct children; a device has none. */
    List<HomeComponent> children();

    default int deviceCount() { return devices().size(); }
}
