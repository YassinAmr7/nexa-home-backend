package com.nexahome.dto;

import jakarta.validation.constraints.NotBlank;

import com.nexahome.entity.ReadingSubscription;

public final class SubscriptionDtos {
    private SubscriptionDtos() {
    }

    public record SubscribeRequest(@NotBlank String deviceId, String metric) {
    }

    public record SubscriptionDto(String id, String homeId, String deviceId, String metric) {
        public static SubscriptionDto from(ReadingSubscription s) {
            return new SubscriptionDto(s.getId(), s.getHomeId(), s.getDeviceId(), s.getMetric());
        }
    }
}
