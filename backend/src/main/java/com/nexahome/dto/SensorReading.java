package com.nexahome.dto;

import java.time.Instant;

public record SensorReading(
        String homeId,
        String deviceId,
        String roomId,
        String metric,
        double value,
        String unit,
        Instant timestamp) {
}
