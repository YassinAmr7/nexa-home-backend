package com.nexahome.builder;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.Operator;
import com.nexahome.service.DeviceRegistry;
import java.util.Objects;

public class TotalPowerCondition implements ICondition {
    private final DeviceRegistry devices;
    private final String homeId;
    private final Operator operator;
    private final double watts;

    public TotalPowerCondition(DeviceRegistry devices, String homeId, Operator operator, double watts) {
        this.devices = Objects.requireNonNull(devices, "Device registry is required");
        if (homeId == null || homeId.isBlank()) throw new IllegalArgumentException("Home ID is required");
        this.homeId = homeId;
        this.operator = Objects.requireNonNull(operator, "Power operator is required");
        if (!Double.isFinite(watts)) throw new IllegalArgumentException("Power threshold must be finite");
        this.watts = watts;
    }

    @Override
    public boolean isMet() {
        double total = devices.listByHome(homeId).stream()
                .mapToDouble(ManagedDevice::getCurrentPowerWatts)
                .sum();
        return operator.test(total, watts);
    }
}
