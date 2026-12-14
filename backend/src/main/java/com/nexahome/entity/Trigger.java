package com.nexahome.entity;

import com.nexahome.dto.SensorReading;
import java.util.Objects;
import com.nexahome.enums.Operator;

public class Trigger {
    private final String deviceId;
    private final String metric;
    private final double threshold;
    private final Operator operator;

    public Trigger(String deviceId, String metric, double threshold, Operator operator) {
        if (deviceId == null || deviceId.isBlank()) throw new IllegalArgumentException("Trigger deviceId is required");
        if (metric == null || metric.isBlank()) throw new IllegalArgumentException("Trigger metric is required");
        if (!Double.isFinite(threshold)) throw new IllegalArgumentException("Trigger threshold must be finite");
        this.deviceId = deviceId;
        this.metric = metric;
        this.threshold = threshold;
        this.operator = Objects.requireNonNull(operator, "Trigger operator is required");
    }

    public double getThreshold() { return threshold; }
    public Operator getOperator() { return operator; }
    public String getDeviceId() { return deviceId; }
    public String getMetric() { return metric; }

    public boolean match(SensorReading reading) {
        return reading != null
                && deviceId.equals(reading.deviceId())
                && metric.equals(reading.metric())
                && Double.isFinite(reading.value())
                && operator.test(reading.value(), threshold);
    }
}