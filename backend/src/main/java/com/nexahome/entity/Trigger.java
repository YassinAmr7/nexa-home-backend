package com.nexahome.entity;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Set;

import com.nexahome.dto.SensorReading;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.enums.Operator;
import com.nexahome.enums.TriggerType;

public class Trigger {
    private final TriggerType type;
    private final String deviceId;
    private final String metric;
    private final double threshold;
    private final Operator operator;
    private final DeviceStatus status;
    private final LocalTime time;
    private final Set<DayOfWeek> days;

    public Trigger(String deviceId, String metric, double threshold, Operator operator) {
        this(TriggerType.SENSOR, requireText(deviceId, "Trigger deviceId is required"),
                requireText(metric, "Trigger metric is required"), threshold,
                Objects.requireNonNull(operator, "Trigger operator is required"), null, null, Set.of());
        if (!Double.isFinite(threshold)) throw new IllegalArgumentException("Trigger threshold must be finite");
    }

    private Trigger(TriggerType type, String deviceId, String metric, double threshold, Operator operator,
                    DeviceStatus status, LocalTime time, Set<DayOfWeek> days) {
        this.type = type;
        this.deviceId = deviceId;
        this.metric = metric;
        this.threshold = threshold;
        this.operator = operator;
        this.status = status;
        this.time = time;
        this.days = days;
    }

    // no days = every day
    public static Trigger atTime(LocalTime time, Set<DayOfWeek> days) {
        LocalTime minute = Objects.requireNonNull(time, "Trigger time is required").truncatedTo(ChronoUnit.MINUTES);
        return new Trigger(TriggerType.TIME, null, null, 0, null, null, minute,
                days == null ? Set.of() : Set.copyOf(days));
    }

    public static Trigger onStatus(String deviceId, DeviceStatus status) {
        return new Trigger(TriggerType.DEVICE_EVENT, requireText(deviceId, "Trigger deviceId is required"), null, 0,
                null, Objects.requireNonNull(status, "Trigger status is required"), null, Set.of());
    }

    public boolean match(SensorReading reading) {
        return type == TriggerType.SENSOR
                && reading != null
                && deviceId.equals(reading.deviceId())
                && metric.equals(reading.metric())
                && Double.isFinite(reading.value())
                && operator.test(reading.value(), threshold);
    }

    public boolean matchesTime(LocalDateTime now) {
        return type == TriggerType.TIME
                && time.equals(now.toLocalTime().truncatedTo(ChronoUnit.MINUTES))
                && (days.isEmpty() || days.contains(now.getDayOfWeek()));
    }

    public boolean matchesStatus(String changedDeviceId, DeviceStatus newStatus) {
        return type == TriggerType.DEVICE_EVENT && deviceId.equals(changedDeviceId) && status == newStatus;
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
        return value;
    }

    public TriggerType getType() { return type; }
    public String getDeviceId() { return deviceId; }
    public String getMetric() { return metric; }
    public double getThreshold() { return threshold; }
    public Operator getOperator() { return operator; }
    public DeviceStatus getStatus() { return status; }
    public LocalTime getTime() { return time; }
    public Set<DayOfWeek> getDays() { return days; }
}
