package com.nexahome.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.nexahome.enums.DeviceStatus;

@Entity
@Table(name = "device_status_change")
public class DeviceStatusChange {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String deviceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeviceStatus status;

    private String message;

    @Column(nullable = false)
    private Instant changedAt;

    protected DeviceStatusChange() {
    }

    public DeviceStatusChange(String deviceId, DeviceStatus status, String message) {
        this.deviceId = deviceId;
        this.status = status;
        this.message = message;
        this.changedAt = Instant.now();
    }

    public DeviceStatus getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public Instant getChangedAt() {
        return changedAt;
    }
}
