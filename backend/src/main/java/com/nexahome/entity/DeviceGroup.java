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
    private String parentId; // null when the group sits directly in the room
    @ElementCollection(fetch = FetchType.EAGER)
    private Set<String> deviceIds = new HashSet<>();

    protected DeviceGroup() { }

    public DeviceGroup(String id, String roomId, String name, Set<String> deviceIds, String parentId) {
        this.parentId = parentId;
        this.id = id;
        this.roomId = roomId;
        this.name = name;
        this.deviceIds = new HashSet<>(deviceIds);
    }

    public String getId() { return id; }
    public String getRoomId() { return roomId; }
    public String getParentId() { return parentId; }
    public boolean removeDevice(String deviceId) { return deviceIds.remove(deviceId); }
    public String getName() { return name; }
    public Set<String> getDeviceIds() { return deviceIds; }
}
