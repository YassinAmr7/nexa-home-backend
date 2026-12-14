package com.nexahome.chain;

import com.nexahome.dto.AlertDtos.AlertDto;
import com.nexahome.entity.Alert;
import com.nexahome.enums.AlertSeverity;
import com.nexahome.repository.AlertRepository;
import com.nexahome.service.LiveFeedPublisher;
import com.nexahome.service.NotificationService;

public class CriticalAlertHandler extends AlertHandler {
    private final AlertRepository alerts;
    private final LiveFeedPublisher feed;
    private final NotificationService notifications;

    public CriticalAlertHandler(AlertRepository alerts, LiveFeedPublisher feed, NotificationService notifications) {
        this.alerts = alerts;
        this.feed = feed;
        this.notifications = notifications;
    }

    @Override
    protected boolean canHandle(Alert alert) {
        return alert.getSeverity() == AlertSeverity.CRITICAL;
    }

    @Override
    protected void process(Alert alert) {
        alerts.save(alert);
        feed.publishAlert(alert.getHomeId(), AlertDto.from(alert));
        notifications.notifyOwners(alert);
    }
}
