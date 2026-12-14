package com.nexahome.builder;

import com.nexahome.dto.SensorReading;
import com.nexahome.observer.SensorObserver;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

public class RecentMotionCondition implements ICondition, SensorObserver {
    private final String deviceId;
    private final Duration window;
    private final boolean expectRecent;
    private final AtomicReference<Instant> lastMotion = new AtomicReference<>(Instant.MIN);

    public RecentMotionCondition(String deviceId, Duration window, boolean expectRecent) {
        if (deviceId == null || deviceId.isBlank()) throw new IllegalArgumentException("Motion deviceId is required");
        if (window == null || window.isZero() || window.isNegative()) throw new IllegalArgumentException("Motion window must be positive");
        this.deviceId = deviceId;
        this.window = window;
        this.expectRecent = expectRecent;
    }

    @Override
    public void onReading(SensorReading reading) {
        if (reading == null || reading.timestamp() == null
                || !deviceId.equals(reading.deviceId())
                || !"motion".equals(reading.metric())
                || !Double.isFinite(reading.value())
                || reading.value() <= 0
                || reading.timestamp().isAfter(Instant.now())) return;
        lastMotion.accumulateAndGet(reading.timestamp(),
                (previous, incoming) -> incoming.isAfter(previous) ? incoming : previous);
    }

    @Override
    public boolean isMet() {
        Instant last = lastMotion.get();
        Instant now = Instant.now();
        boolean recent = !last.equals(Instant.MIN)
                && !last.isBefore(now.minus(window))
                && !last.isAfter(now);
        return recent == expectRecent;
    }
}
