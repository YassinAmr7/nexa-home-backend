package com.nexahome.service;

import java.util.List;
import com.nexahome.adapter.ManagedDevice;
import com.nexahome.composite.ComponentGroup;
import com.nexahome.composite.DeviceLeaf;
import com.nexahome.entity.DeviceGroup;
import com.nexahome.entity.Floor;
import com.nexahome.entity.Room;
import com.nexahome.repository.DeviceGroupRepository;
import com.nexahome.repository.FloorRepository;
import com.nexahome.repository.RoomRepository;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Service;

/** Builds the Composite tree: home, floors, rooms, groups, devices. */
@Service
public class HomeTreeBuilder {
    private final FloorRepository floors;
    private final RoomRepository rooms;
    private final DeviceGroupRepository groups;
    private final DeviceRegistry devices;

    public HomeTreeBuilder(FloorRepository floors, RoomRepository rooms, DeviceGroupRepository groups,
                           DeviceRegistry devices) {
        this.floors = floors;
        this.rooms = rooms;
        this.groups = groups;
        this.devices = devices;
    }

    /** Every group in the home by id; the home itself is under homeId. */
    public Map<String, ComponentGroup> build(String homeId) {
        Map<String, ComponentGroup> nodes = new HashMap<>();
        Map<String, ComponentGroup> groupOfDevice = new HashMap<>();
        ComponentGroup home = new ComponentGroup("Home");
        nodes.put(homeId, home);

        for (Floor floor : floors.findByHomeId(homeId)) {
            ComponentGroup floorNode = new ComponentGroup(floor.getName());
            home.add(floorNode);
            nodes.put(floor.getId(), floorNode);
            for (Room room : rooms.findByFloorId(floor.getId())) {
                ComponentGroup roomNode = new ComponentGroup(room.getName());
                floorNode.add(roomNode);
                nodes.put(room.getId(), roomNode);
                List<DeviceGroup> roomGroups = groups.findByRoomId(room.getId());
                for (DeviceGroup group : roomGroups) {
                    ComponentGroup groupNode = new ComponentGroup(group.getName());
                    nodes.put(group.getId(), groupNode);
                    group.getDeviceIds().forEach(id -> groupOfDevice.put(id, groupNode));
                }
                // attach after all nodes exist, so a child can be read before its parent
                for (DeviceGroup group : roomGroups) {
                    ComponentGroup parent = group.getParentId() == null ? roomNode : nodes.get(group.getParentId());
                    parent.add(nodes.get(group.getId()));
                }
            }
        }
        for (ManagedDevice device : devices.listByHome(homeId)) {
            ComponentGroup parent = groupOfDevice.getOrDefault(device.getId(),
                    nodes.getOrDefault(device.getRoomId(), home));
            parent.add(new DeviceLeaf(device));
        }
        return nodes;
    }
}
