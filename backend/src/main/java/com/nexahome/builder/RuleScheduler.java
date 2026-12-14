package com.nexahome.builder;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Drives the rules that do not start from a sensor reading
@Component
public class RuleScheduler {
    private final RuleEngine engine;
    private final Clock clock;
    private LocalDateTime lastMinute;

    public RuleScheduler(RuleEngine engine, Clock clock) {
        this.engine = engine;
        this.clock = clock;
        this.lastMinute = currentMinute();
    }

    @Scheduled(fixedDelay = 1000)
    public void tick() {
        engine.processDeviceEvents();
        LocalDateTime minute = currentMinute();
        if (minute.isAfter(lastMinute)) {
            lastMinute = minute;
            engine.onTime(minute);
        }
    }

    private LocalDateTime currentMinute() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MINUTES);
    }
}
