package com.nexahome.observer;

import org.springframework.stereotype.Component;

import com.nexahome.dto.SensorReading;
import com.nexahome.repository.ReadingSubscriptionRepository;
import com.nexahome.service.HouseholdService;
import com.nexahome.service.LiveFeedPublisher;

// Passes each reading on to the users who follow that device
@Component
public class UserSubscriptionObserver implements SensorObserver {
    private final ReadingSubscriptionRepository subscriptions;
    private final HouseholdService households;
    private final LiveFeedPublisher feed;

    public UserSubscriptionObserver(ReadingSubscriptionRepository subscriptions, HouseholdService households,
                                    LiveFeedPublisher feed, SensorHub hub) {
        this.subscriptions = subscriptions;
        this.households = households;
        this.feed = feed;
        hub.attach(this);
    }

    @Override
    public void onReading(SensorReading reading) {
        subscriptions.findByDeviceId(reading.deviceId()).stream()
                .filter(s -> s.wants(reading.metric()))
                // someone removed from the home stops getting updates
                .filter(s -> households.findAccessProfile(s.getUserId(), s.getHomeId()).isPresent())
                .forEach(s -> feed.publishToUser(s.getUserId(), reading));
    }
}
