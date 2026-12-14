package com.nexahome.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.chain.AlertHandler;
import com.nexahome.chain.CriticalAlertHandler;
import com.nexahome.chain.InfoAlertHandler;
import com.nexahome.chain.WarningAlertHandler;
import com.nexahome.dto.AlertDtos.AlertDto;
import com.nexahome.entity.Alert;
import com.nexahome.enums.AlertSeverity;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.enums.Role;
import com.nexahome.exception.NotFoundException;
import com.nexahome.repository.AlertRepository;

@Service
public class AlertService {
    private static final String SYSTEM = "system";

    private final AlertRepository alerts;
    private final HouseholdService households;
    private final LiveFeedPublisher feed;
    private final NotificationService notifications;
    private final Duration escalateAfter;
    private final AlertHandler chain;
    private final Map<String, DeviceStatus> lastStatus = new ConcurrentHashMap<>();

    public AlertService(AlertRepository alerts, HouseholdService households, LiveFeedPublisher feed,
                        NotificationService notifications,
                        @Value("${nexa.alerts.escalation-seconds:30}") long escalationSeconds) {
        this.alerts = alerts;
        this.households = households;
        this.feed = feed;
        this.notifications = notifications;
        this.escalateAfter = Duration.ofSeconds(escalationSeconds);

        AlertHandler info = new InfoAlertHandler(alerts);
        info.setNext(new WarningAlertHandler(alerts, feed))
                .setNext(new CriticalAlertHandler(alerts, feed, notifications));
        this.chain = info;
    }

    public void raise(String homeId, String deviceId, AlertSeverity severity, String message) {
        chain.handle(new Alert(homeId, deviceId, severity, message));
    }

    public void onDeviceChanged(ManagedDevice device) {
        DeviceStatus now = device.getStatus();
        DeviceStatus before = lastStatus.put(device.getId(), now);
        if (now == before) {
            return;
        }
        String homeId = device.getHomeId();
        if (now == DeviceStatus.FAULT) {
            raise(homeId, device.getId(), AlertSeverity.CRITICAL,
                    device.getName() + " " + device.getStatusMessage());
        } else if (now == DeviceStatus.OFFLINE) {
            raise(homeId, device.getId(), AlertSeverity.WARNING, device.getName() + " is unreachable");
        } else if (before == DeviceStatus.FAULT || before == DeviceStatus.OFFLINE) {
            resolveForDevice(device.getId());
            raise(homeId, device.getId(), AlertSeverity.INFO, device.getName() + " is back to normal");
        }
    }

    @Transactional(readOnly = true)
    public List<AlertDto> list(String userId, String homeId, boolean onlyOpen) {
        households.requireMember(userId, homeId);
        List<Alert> found = onlyOpen
                ? alerts.findByHomeIdAndAcknowledgedFalseAndResolvedFalseOrderByCreatedAtDesc(homeId)
                : alerts.findByHomeIdOrderByCreatedAtDesc(homeId);
        return found.stream().map(AlertDto::from).toList();
    }

    @Transactional
    public AlertDto acknowledge(String userId, String homeId, String alertId) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        Alert alert = alerts.findById(alertId)
                .filter(a -> a.getHomeId().equals(homeId))
                .orElseThrow(() -> new NotFoundException("Alert", alertId));
        alert.acknowledge(userId);
        return AlertDto.from(alerts.save(alert));
    }

    @Transactional
    public AlertDto resolve(String userId, String homeId, String alertId) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        Alert alert = alerts.findById(alertId)
                .filter(a -> a.getHomeId().equals(homeId))
                .orElseThrow(() -> new NotFoundException("Alert", alertId));
        alert.resolve(userId);
        AlertDto saved = AlertDto.from(alerts.save(alert));
        feed.publishAlert(homeId, saved);
        return saved;
    }

    // critical alerts that nobody has acknowledged for too long go to every member of the home
    @Transactional
    public int escalateOverdue(Instant now) {
        List<Alert> overdue = alerts.findBySeverityAndEscalatedFalseAndAcknowledgedFalseAndResolvedFalseAndCreatedAtBefore(
                AlertSeverity.CRITICAL, now.minus(escalateAfter));
        for (Alert alert : overdue) {
            alert.escalate();
            alerts.save(alert);
            notifications.notifyAll(alert);
            feed.publishAlert(alert.getHomeId(), AlertDto.from(alert));
        }
        return overdue.size();
    }

    // the device is working again, so the problems raised for it are over
    private void resolveForDevice(String deviceId) {
        for (Alert alert : alerts.findByDeviceIdAndResolvedFalse(deviceId)) {
            alert.resolve(SYSTEM);
            alerts.save(alert);
            feed.publishAlert(alert.getHomeId(), AlertDto.from(alert));
        }
    }
}
