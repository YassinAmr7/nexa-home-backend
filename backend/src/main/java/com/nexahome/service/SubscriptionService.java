package com.nexahome.service;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.nexahome.dto.SubscriptionDtos.SubscriptionDto;
import com.nexahome.entity.ReadingSubscription;
import com.nexahome.exception.ConflictException;
import com.nexahome.exception.NotFoundException;
import com.nexahome.repository.ReadingSubscriptionRepository;

@Service
public class SubscriptionService {
    private static final Set<String> METRICS = Set.of("temperature", "humidity", "motion", "battery", "powerW");

    private final ReadingSubscriptionRepository subscriptions;
    private final DeviceRegistry devices;
    private final HouseholdService households;

    public SubscriptionService(ReadingSubscriptionRepository subscriptions, DeviceRegistry devices,
                               HouseholdService households) {
        this.subscriptions = subscriptions;
        this.devices = devices;
        this.households = households;
    }

    public List<SubscriptionDto> list(String userId) {
        return subscriptions.findByUserId(userId).stream().map(SubscriptionDto::from).toList();
    }

    public SubscriptionDto subscribe(String userId, String deviceId, String metric) {
        String homeId = devices.require(deviceId).getHomeId();
        households.requireMember(userId, homeId);
        if (metric != null && !METRICS.contains(metric)) {
            throw new IllegalArgumentException("Unknown metric '" + metric + "'");
        }
        boolean exists = subscriptions.findByUserId(userId).stream()
                .anyMatch(s -> s.getDeviceId().equals(deviceId) && Objects.equals(s.getMetric(), metric));
        if (exists) {
            throw new ConflictException("ALREADY_SUBSCRIBED", "You already follow this device");
        }
        return SubscriptionDto.from(subscriptions.save(new ReadingSubscription(userId, homeId, deviceId, metric)));
    }

    public void unsubscribe(String userId, String subscriptionId) {
        ReadingSubscription subscription = subscriptions.findById(subscriptionId)
                .filter(s -> s.getUserId().equals(userId))
                .orElseThrow(() -> new NotFoundException("Subscription", subscriptionId));
        subscriptions.delete(subscription);
    }
}
