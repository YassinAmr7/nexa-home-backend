package com.nexahome.entity;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "device_group")
public class DeviceGroup {
    @Id private String id;
    private String roomId;
    private String name;
    @ElementCollection(fetch = FetchType.EAGER)
    private Set<String> deviceIds = new HashSet<>();

    protected DeviceGroup() { }

    public DeviceGroup(String id, String roomId, String name, Set<String> deviceIds) {
        this.id = id;
        this.roomId = roomId;
        this.name = name;
        this.deviceIds = new HashSet<>(deviceIds);
    }

    public String getId() { return id; }
    public String getRoomId() { return roomId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Set<String> getDeviceIds() { return deviceIds; }
    public void replaceDevices(Set<String> ids) {
        deviceIds.clear();
        deviceIds.addAll(ids);
    }
}
