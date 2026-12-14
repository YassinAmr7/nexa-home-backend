package com.nexahome.dto;

import java.time.Instant;

import com.nexahome.entity.Alert;
import com.nexahome.enums.AlertSeverity;

public final class AlertDtos {
    private AlertDtos() {
    }

    public record AlertDto(String id, String homeId, String deviceId, AlertSeverity severity, String message,
                           Instant createdAt, boolean escalated, boolean acknowledged, String acknowledgedBy,
                           boolean resolved, String resolvedBy, Instant resolvedAt) {
        public static AlertDto from(Alert a) {
            return new AlertDto(a.getId(), a.getHomeId(), a.getDeviceId(), a.getSeverity(), a.getMessage(),
                    a.getCreatedAt(), a.isEscalated(), a.isAcknowledged(), a.getAcknowledgedBy(),
                    a.isResolved(), a.getResolvedBy(), a.getResolvedAt());
        }
    }
}
