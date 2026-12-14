package com.nexahome.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "notification")
public class Notification {
    @Id
    private String id;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String homeId;

    @Column(nullable = false)
    private String alertId;

    @Column(nullable = false)
    private String message;

    @Column(nullable = false)
    private Instant createdAt;

    private boolean seen;

    protected Notification() {
    }

    public Notification(String userId, Alert alert) {
        this.id = UUID.randomUUID().toString();
        this.userId = userId;
        this.homeId = alert.getHomeId();
        this.alertId = alert.getId();
        this.message = alert.getMessage();
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getHomeId() {
        return homeId;
    }

    public String getAlertId() {
        return alertId;
    }

    public String getMessage() {
        return message;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isSeen() {
        return seen;
    }

    public void markSeen() {
        this.seen = true;
    }
}
