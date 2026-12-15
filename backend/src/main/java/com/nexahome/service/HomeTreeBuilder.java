package com.nexahome.service;

import java.util.List;
import com.nexahome.adapter.ManagedDevice;
import com.nexahome.composite.ComponentGroup;
import com.nexahome.composite.DeviceLeaf;
import com.nexahome.composite.HomeComponent.Type;
import com.nexahome.entity.DeviceGroup;
import com.nexahome.entity.Floor;
import com.nexahome.entity.Room;
import com.nexahome.repository.DeviceGroupRepository;
import com.nexahome.repository.FloorRepository;
import com.nexahome.repository.RoomRepository;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

/** Builds the Composite tree: home, floors, rooms, groups, subgroups, devices. */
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
        ComponentGroup home = new ComponentGroup(homeId, Type.HOME, "Home");
        nodes.put(homeId, home);

        for (Floor floor : floors.findByHomeId(homeId)) {
            ComponentGroup floorNode = new ComponentGroup(floor.getId(), Type.FLOOR, floor.getName());
            home.add(floorNode);
            nodes.put(floor.getId(), floorNode);
            for (Room room : rooms.findByFloorId(floor.getId())) {
                ComponentGroup roomNode = new ComponentGroup(room.getId(), Type.ROOM, room.getName());
                floorNode.add(roomNode);
                nodes.put(room.getId(), roomNode);

                List<DeviceGroup> roomGroups = groups.findByRoomId(room.getId());
                Map<String, ComponentGroup> groupNodes = new HashMap<>();
                for (DeviceGroup group : roomGroups) {
                    ComponentGroup groupNode = new ComponentGroup(group.getId(), Type.GROUP, group.getName());
                    groupNodes.put(group.getId(), groupNode);
                    nodes.put(group.getId(), groupNode);
                    group.getDeviceIds().forEach(id -> groupOfDevice.put(id, groupNode));
                }

                for (DeviceGroup group : roomGroups) {
                    ComponentGroup groupNode = groupNodes.get(group.getId());
                    String parentId = group.getParentGroupId();
                    ComponentGroup parentNode = (parentId != null && groupNodes.containsKey(parentId)
                            && !createsCycle(group.getId(), parentId, roomGroups))
                            ? groupNodes.get(parentId)
                            : roomNode;
                    parentNode.add(groupNode);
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

    private boolean createsCycle(String childGroupId, String parentGroupId, List<DeviceGroup> roomGroups) {
        Map<String, String> parentMap = new HashMap<>();
        for (DeviceGroup g : roomGroups) {
            if (g.getParentGroupId() != null) {
                parentMap.put(g.getId(), g.getParentGroupId());
            }
        }
        Set<String> visited = new HashSet<>();
        visited.add(childGroupId);
        String cursor = parentGroupId;
        while (cursor != null) {
            if (!visited.add(cursor)) {
                return true;
            }
            cursor = parentMap.get(cursor);
        }
        return false;
    }
}