package com.nexahome.entity;

import java.time.Instant;
import java.util.UUID;

import com.nexahome.enums.AlertSeverity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "alert")
public class Alert {
    @Id
    private String id;

    @Column(nullable = false)
    private String homeId;

    private String deviceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertSeverity severity;

    @Column(nullable = false)
    private String message;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean escalated;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean acknowledged;

    private String acknowledgedBy;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean resolved;

    private String resolvedBy;

    private Instant resolvedAt;

    protected Alert() {
    }

    public Alert(String homeId, String deviceId, AlertSeverity severity, String message) {
        this.id = UUID.randomUUID().toString();
        this.homeId = homeId;
        this.deviceId = deviceId;
        this.severity = severity;
        this.message = message;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getHomeId() {
        return homeId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public AlertSeverity getSeverity() {
        return severity;
    }

    public String getMessage() {
        return message;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isEscalated() {
        return escalated;
    }

    public boolean isAcknowledged() {
        return acknowledged;
    }

    public String getAcknowledgedBy() {
        return acknowledgedBy;
    }

    public boolean isResolved() {
        return resolved;
    }

    public String getResolvedBy() {
        return resolvedBy;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public void escalate() {
        this.escalated = true;
    }

    public void acknowledge(String userId) {
        this.acknowledged = true;
        this.acknowledgedBy = userId;
    }

    public void resolve(String userId) {
        if (!acknowledged) {
            acknowledge(userId);
        }
        this.resolved = true;
        this.resolvedBy = userId;
        this.resolvedAt = Instant.now();
    }
}
