package com.nexahome.builder;

import com.nexahome.dto.SensorReading;
import java.time.Duration;
import java.time.Instant;

public class RecentMotionCondition implements ICondition {
    private final String deviceId;
    private final Duration window;
    private final boolean expectRecent;
    private volatile Instant lastMotion = Instant.MIN;

    public RecentMotionCondition(String deviceId, Duration window, boolean expectRecent) {
        this.deviceId = deviceId;
        this.window = window;
        this.expectRecent = expectRecent;
    }

    public void onReading(SensorReading r) {
        if (deviceId != null && !deviceId.equals(r.deviceId())) return;
        if ("motion".equals(r.metric()) && r.value() > 0) {
            lastMotion = Instant.now();
        }
    }

    @Override
    public boolean isMet() {
        boolean recent = Duration.between(lastMotion, Instant.now()).compareTo(window) <= 0;
        return recent == expectRecent;
    }
}