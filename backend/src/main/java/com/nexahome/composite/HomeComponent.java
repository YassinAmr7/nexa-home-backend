package com.nexahome.composite;

import com.nexahome.adapter.ManagedDevice;
import java.util.List;

/** Component: what a single device and a whole group can both do. */
public interface HomeComponent {
    String name();
    void turnOff();
    double powerWatts();
    List<ManagedDevice> devices();
}
