package com.nexahome.chain;

import com.nexahome.dto.AlertDtos.AlertDto;
import com.nexahome.entity.Alert;
import com.nexahome.enums.AlertSeverity;
import com.nexahome.repository.AlertRepository;
import com.nexahome.service.LiveFeedPublisher;

public class CriticalAlertHandler extends AlertHandler {
    private final AlertRepository alerts;
    private final LiveFeedPublisher feed;

    public CriticalAlertHandler(AlertRepository alerts, LiveFeedPublisher feed) {
        this.alerts = alerts;
        this.feed = feed;
    }

    @Override
    protected boolean canHandle(Alert alert) {
        return alert.getSeverity() == AlertSeverity.CRITICAL;
    }

    @Override
    protected void process(Alert alert) {
        alert.escalate();
        alerts.save(alert);
        feed.publishAlert(alert.getHomeId(), AlertDto.from(alert));
    }
}
