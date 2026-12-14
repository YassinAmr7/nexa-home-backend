package com.nexahome.builder;

import java.time.LocalTime;
import java.util.Objects;

public class TimeRangeCondition implements ICondition {
    private final LocalTime from;
    private final LocalTime to;

    public TimeRangeCondition(LocalTime from, LocalTime to) {
        this.from = Objects.requireNonNull(from, "Start time is required");
        this.to = Objects.requireNonNull(to, "End time is required");
    }

    @Override
    public boolean isMet() {
        LocalTime now = LocalTime.now();
        // Equal endpoints represent a full-day window. Overnight ranges wrap midnight.
        if (from.equals(to)) return true;
        if (from.isBefore(to)) return !now.isBefore(from) && now.isBefore(to);
        return !now.isBefore(from) || now.isBefore(to);
    }
}
