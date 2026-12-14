package com.nexahome.dto;

import java.time.Instant;

import com.nexahome.entity.Notification;

public final class NotificationDtos {
    private NotificationDtos() {
    }

    public record NotificationDto(String id, String homeId, String alertId, String message, Instant createdAt,
                                  boolean read) {
        public static NotificationDto from(Notification n) {
            return new NotificationDto(n.getId(), n.getHomeId(), n.getAlertId(), n.getMessage(), n.getCreatedAt(),
                    n.isSeen());
        }
    }
}
