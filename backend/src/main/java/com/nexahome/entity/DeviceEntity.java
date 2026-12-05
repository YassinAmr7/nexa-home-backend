package com.nexahome.entity;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Table;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.enums.Vendor;

@Entity
@Table(name = "device")
public class DeviceEntity {
    @Id
    private String id;

    @Column(nullable = false)
    private String householdId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Vendor vendor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeviceKind kind;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String roomId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeviceStatus status;

    private String statusMessage;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "device_setting")
    @MapKeyColumn(name = "setting_key")
    @Column(name = "setting_value")
    private Map<String, String> settings = new HashMap<>();

    @Column(nullable = false)
    private Instant createdAt;

    protected DeviceEntity() {
    }

    public DeviceEntity(String id, String householdId, Vendor vendor, DeviceKind kind, String name, String roomId) {
        this.id = id;
        this.householdId = householdId;
        this.vendor = vendor;
        this.kind = kind;
        this.name = name;
        this.roomId = roomId;
        this.status = DeviceStatus.OFF;
        this.createdAt = Instant.now();
    }

    public void capture(ManagedDevice device) {
        this.status = device.getStatus();
        this.statusMessage = device.getStatusMessage();
        this.settings = new HashMap<>(device.snapshotSettings());
    }

    public String getId() {
        return id;
    }

    public String getHouseholdId() {
        return householdId;
    }

    public Vendor getVendor() {
        return vendor;
    }

    public DeviceKind getKind() {
        return kind;
    }

    public String getName() {
        return name;
    }

    public String getRoomId() {
        return roomId;
    }

    public DeviceStatus getStatus() {
        return status;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public Map<String, String> getSettings() {
        return settings;
    }
}
