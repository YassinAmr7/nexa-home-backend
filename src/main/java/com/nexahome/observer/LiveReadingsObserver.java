package com.nexahome.observer;

import com.nexahome.dto.SensorReading;
import com.nexahome.service.LiveFeedPublisher;
import org.springframework.stereotype.Component;

@Component
public class LiveReadingsObserver implements SensorObserver {
    private final LiveFeedPublisher feed;

    public LiveReadingsObserver(LiveFeedPublisher feed, SensorHub hub) {
        this.feed = feed;
        hub.attach(this);
    }

    @Override
    public void onReading(SensorReading r) {         // ⚠️ اسم الـ method
        feed.publishReading(r.homeId(), r);          // homeId() افتراض، راجعي SensorReading
    }
}