package com.nexahome.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "reading_subscription")
public class ReadingSubscription {
    @Id
    private String id;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String homeId;

    @Column(nullable = false)
    private String deviceId;

    private String metric; // null = every metric of the device

    protected ReadingSubscription() {
    }

    public ReadingSubscription(String userId, String homeId, String deviceId, String metric) {
        this.id = UUID.randomUUID().toString();
        this.userId = userId;
        this.homeId = homeId;
        this.deviceId = deviceId;
        this.metric = metric;
    }

    public boolean wants(String readingMetric) {
        return metric == null || metric.equals(readingMetric);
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

    public String getDeviceId() {
        return deviceId;
    }

    public String getMetric() {
        return metric;
    }
}
