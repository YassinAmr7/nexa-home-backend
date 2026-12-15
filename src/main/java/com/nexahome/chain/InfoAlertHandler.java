package com.nexahome.chain;

import com.nexahome.entity.Alert;
import com.nexahome.enums.AlertSeverity;
import com.nexahome.repository.AlertRepository;

public class InfoAlertHandler extends AlertHandler {
    private final AlertRepository alerts;

    public InfoAlertHandler(AlertRepository alerts) {
        this.alerts = alerts;
    }

    @Override
    protected boolean canHandle(Alert alert) {
        return alert.getSeverity() == AlertSeverity.INFO;
    }

    @Override
    protected void process(Alert alert) {
        alerts.save(alert);
    }
}
