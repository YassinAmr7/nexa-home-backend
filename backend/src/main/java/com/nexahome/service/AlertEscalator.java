package com.nexahome.service;

import java.time.Instant;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AlertEscalator {
    private final AlertService alerts;

    public AlertEscalator(AlertService alerts) {
        this.alerts = alerts;
    }

    @Scheduled(fixedDelayString = "${nexa.alerts.check-interval-ms:5000}")
    public void escalate() {
        alerts.escalateOverdue(Instant.now());
    }
}
