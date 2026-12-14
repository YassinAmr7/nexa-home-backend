package com.nexahome.builder;

import com.nexahome.adapter.SmartDevice;
import com.nexahome.enums.Operator;
import com.nexahome.service.DeviceRegistry;
import java.util.Objects;

public class StateCondition implements ICondition {
    private final DeviceRegistry devices;
    private final String deviceId;
    private final String metric;
    private final Operator operator;
    private final double value;

    public StateCondition(DeviceRegistry devices, String deviceId, String metric, Operator operator, double value) {
        this.devices = Objects.requireNonNull(devices, "Device registry is required");
        if (deviceId == null || deviceId.isBlank()) throw new IllegalArgumentException("Condition deviceId is required");
        if (metric == null || metric.isBlank()) throw new IllegalArgumentException("Condition metric is required");
        this.deviceId = deviceId;
        this.metric = metric;
        this.operator = Objects.requireNonNull(operator, "Condition operator is required");
        if (!Double.isFinite(value)) throw new IllegalArgumentException("Condition value must be finite");
        this.value = value;
    }

    @Override
    public boolean isMet() {
        SmartDevice device = devices.require(deviceId);
        Object reading = device.getReadings().get(metric);
        return reading instanceof Number number && operator.test(number.doubleValue(), value);
    }
}