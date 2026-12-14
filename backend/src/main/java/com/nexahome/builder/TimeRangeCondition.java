package com.nexahome.builder;

import java.time.LocalTime;

public class TimeRangeCondition implements ICondition {
    private final LocalTime from;
    private final LocalTime to;

    public TimeRangeCondition(LocalTime from, LocalTime to) {
        this.from = from;
        this.to = to;
    }

    @Override
    public boolean isMet() {
        LocalTime now = LocalTime.now();
        if (from.isBefore(to)) {
            return !now.isBefore(from) && now.isBefore(to);
        }
        return !now.isBefore(from) || now.isBefore(to);
    }
}