package com.nexahome.builder;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.service.DeviceRegistry;

public class TotalPowerCondition implements ICondition {
    private final DeviceRegistry devices;
    private final String homeId;
    private final Operator operator;
    private final double watts;

    public TotalPowerCondition(DeviceRegistry devices, String homeId,
                               Operator operator, double watts) {
        this.devices = devices;
        this.homeId = homeId;
        this.operator = operator;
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