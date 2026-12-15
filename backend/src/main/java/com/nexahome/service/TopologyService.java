package com.nexahome.service;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.composite.DeviceLeaf;
import com.nexahome.composite.HomeComponent;
import com.nexahome.dto.TopologyDtos.*;
import com.nexahome.entity.DeviceGroup;
import com.nexahome.entity.Floor;
import com.nexahome.entity.Room;
import com.nexahome.enums.Role;
import com.nexahome.exception.ConflictException;
import com.nexahome.exception.NotFoundException;
import com.nexahome.repository.DeviceGroupRepository;
import com.nexahome.repository.FloorRepository;
import com.nexahome.repository.RoomRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Floors, rooms and device groups of a home (the stored shape of the Composite tree). */
@Service
public class TopologyService {
    private final HouseholdService households;
    private final DeviceRegistry devices;
    private final HomeTreeBuilder treeBuilder;
    private final FloorRepository floors;
    private final RoomRepository rooms;
    private final DeviceGroupRepository groups;

    public TopologyService(HouseholdService households, DeviceRegistry devices, HomeTreeBuilder treeBuilder,
                           FloorRepository floors, RoomRepository rooms, DeviceGroupRepository groups) {
        this.households = households;
        this.devices = devices;
        this.treeBuilder = treeBuilder;
        this.floors = floors;
        this.rooms = rooms;
        this.groups = groups;
    }

    // ---------- read ----------

    public List<FloorDto> list(String userId, String homeId) {
        households.requireMember(userId, homeId);
        return floors.findByHomeId(homeId).stream().map(f -> new FloorDto(f.getId(), f.getName(),
                rooms.findByFloorId(f.getId()).stream().map(r -> new RoomDto(r.getId(), r.getName(),
                        groups.findByRoomId(r.getId()).stream()
                                .map(this::toDto)
                                .toList()))
                        .toList()))
                .toList();
    }

    /** The whole Composite tree: home, floors, rooms, groups and devices, with power summed per node. */
    public TreeNodeDto tree(String userId, String homeId) {
        households.requireMember(userId, homeId);
        return toNode(treeBuilder.build(homeId).get(homeId));
    }

    private TreeNodeDto toNode(HomeComponent node) {
        List<TreeNodeDto> kids = node.children().stream().map(this::toNode).toList();
        var status = node instanceof DeviceLeaf leaf ? leaf.device().getStatus() : null;
        return new TreeNodeDto(node.id(), node.type().name(), node.name(), round1(node.powerWatts()),
                node.deviceCount(), status, kids);
    }

    // ---------- floors ----------

    public FloorDto addFloor(String userId, String homeId, String name) {
        requireEditor(userId, homeId);
        Floor floor = floors.save(new Floor(UUID.randomUUID().toString(), homeId, name.trim()));
        return new FloorDto(floor.getId(), floor.getName(), List.of());
    }

    public FloorDto renameFloor(String userId, String homeId, String floorId, String name) {
        requireEditor(userId, homeId);
        Floor floor = findFloor(homeId, floorId);
        floor.setName(name.trim());
        floors.save(floor);
        return list(userId, homeId).stream().filter(f -> f.id().equals(floorId)).findFirst().orElseThrow();
    }

    public void deleteFloor(String userId, String homeId, String floorId) {
        requireEditor(userId, homeId);
        Floor floor = findFloor(homeId, floorId);
        if (!rooms.findByFloorId(floorId).isEmpty()) {
            throw new ConflictException("FLOOR_NOT_EMPTY", "Delete the rooms of " + floor.getName() + " first");
        }
        floors.delete(floor);
    }

    // ---------- rooms ----------

    public RoomDto addRoom(String userId, String homeId, String floorId, String name) {
        requireEditor(userId, homeId);
        findFloor(homeId, floorId);
        Room room = rooms.save(new Room(UUID.randomUUID().toString(), floorId, name.trim()));
        return new RoomDto(room.getId(), room.getName(), List.of());
    }

    public RoomDto renameRoom(String userId, String homeId, String roomId, String name) {
        requireEditor(userId, homeId);
        Room room = findRoom(homeId, roomId);
        room.setName(name.trim());
        rooms.save(room);
        return new RoomDto(room.getId(), room.getName(), groupDtos(roomId));
    }

    public void deleteRoom(String userId, String homeId, String roomId) {
        requireEditor(userId, homeId);
        Room room = findRoom(homeId, roomId);
        boolean hasDevices = devices.listByHome(homeId).stream().anyMatch(d -> roomId.equals(d.getRoomId()));
        if (hasDevices) {
            throw new ConflictException("ROOM_NOT_EMPTY", "Remove the devices from " + room.getName() + " first");
        }
        groups.deleteAll(groups.findByRoomId(roomId)); // groups cannot live without their room
        rooms.delete(room);
    }

    // ---------- groups ----------

    public GroupDto addGroup(String userId, String homeId, String roomId, GroupRequest req) {
        requireEditor(userId, homeId);
        findRoom(homeId, roomId);
        String parentId = normalizeParentGroupId(homeId, roomId, null, req.parentGroupId());
        checkGroupDevices(homeId, roomId, req.deviceIds(), null);
        DeviceGroup group = groups.save(
                new DeviceGroup(UUID.randomUUID().toString(), roomId, parentId, req.name().trim(), req.deviceIds()));
        return toDto(group);
    }

    /** Replaces the name, optional parent group and the devices of a group. */
    public GroupDto updateGroup(String userId, String homeId, String groupId, GroupRequest req) {
        requireEditor(userId, homeId);
        DeviceGroup group = findGroup(homeId, groupId);
        String parentId = normalizeParentGroupId(homeId, group.getRoomId(), groupId, req.parentGroupId());
        checkGroupDevices(homeId, group.getRoomId(), req.deviceIds(), groupId);
        group.setName(req.name().trim());
        group.setParentGroupId(parentId);
        group.replaceDevices(req.deviceIds());
        return toDto(groups.save(group));
    }

    /** Deleting a group only ungroups its devices; any subgroups move up under the room. */
    public void deleteGroup(String userId, String homeId, String groupId) {
        requireEditor(userId, homeId);
        DeviceGroup group = findGroup(homeId, groupId);
        for (DeviceGroup child : groups.findByParentGroupId(groupId)) {
            child.setParentGroupId(null);
            groups.save(child);
        }
        groups.delete(group);
    }

    /** Called when a device is removed, so no group keeps a dead id. */
    public void onDeviceRemoved(String deviceId) {
        for (DeviceGroup group : groups.findAll()) {
            if (!group.getDeviceIds().contains(deviceId)) continue;
            group.getDeviceIds().remove(deviceId);
            if (group.getDeviceIds().isEmpty() && groups.findByParentGroupId(group.getId()).isEmpty()) {
                groups.delete(group);
            } else {
                groups.save(group);
            }
        }
    }

    // ---------- lookups ----------

    public void requireRoom(String homeId, String roomId) {
        findRoom(homeId, roomId);
    }

    private void requireEditor(String userId, String homeId) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
    }

    private Floor findFloor(String homeId, String floorId) {
        return floors.findByHomeId(homeId).stream().filter(f -> f.getId().equals(floorId)).findFirst()
                .orElseThrow(() -> new NotFoundException("Floor", floorId));
    }

    private Room findRoom(String homeId, String roomId) {
        return floors.findByHomeId(homeId).stream()
                .flatMap(f -> rooms.findByFloorId(f.getId()).stream())
                .filter(r -> r.getId().equals(roomId)).findFirst()
                .orElseThrow(() -> new NotFoundException("Room", roomId));
    }

    private DeviceGroup findGroup(String homeId, String groupId) {
        return floors.findByHomeId(homeId).stream()
                .flatMap(f -> rooms.findByFloorId(f.getId()).stream())
                .flatMap(r -> groups.findByRoomId(r.getId()).stream())
                .filter(g -> g.getId().equals(groupId)).findFirst()
                .orElseThrow(() -> new NotFoundException("Group", groupId));
    }

    private String normalizeParentGroupId(String homeId, String roomId, String currentGroupId, String rawParentId) {
        if (rawParentId == null || rawParentId.isBlank()) {
            return null;
        }
        String parentId = rawParentId.trim();
        DeviceGroup parent = findGroup(homeId, parentId);
        if (!roomId.equals(parent.getRoomId())) {
            throw new IllegalArgumentException("Parent group must belong to the same room");
        }
        Set<String> visited = new HashSet<>();
        if (currentGroupId != null) {
            visited.add(currentGroupId);
        }
        String cursor = parent.getId();
        while (cursor != null) {
            if (!visited.add(cursor)) {
                throw new IllegalArgumentException("Group hierarchy cannot contain a cycle");
            }
            DeviceGroup current = groups.findById(cursor).orElse(null);
            cursor = current != null ? current.getParentGroupId() : null;
        }
        return parentId;
    }

    /** Every device must exist, live in this room and not already belong to another group. */
    private void checkGroupDevices(String homeId, String roomId, Set<String> deviceIds, String ignoreGroupId) {
        List<DeviceGroup> others = groups.findByRoomId(roomId).stream()
                .filter(g -> !g.getId().equals(ignoreGroupId)).toList();
        for (String deviceId : deviceIds) {
            ManagedDevice device = devices.require(deviceId);
            boolean grouped = others.stream().anyMatch(g -> g.getDeviceIds().contains(deviceId));
            if (!homeId.equals(device.getHomeId()) || !roomId.equals(device.getRoomId()) || grouped) {
                throw new IllegalArgumentException(device.getName() + " is not a free device in this room");
            }
        }
    }

    private List<GroupDto> groupDtos(String roomId) {
        return groups.findByRoomId(roomId).stream().map(this::toDto).toList();
    }

    private GroupDto toDto(DeviceGroup g) {
        return new GroupDto(g.getId(), g.getName(), g.getDeviceIds(), g.getParentGroupId());
    }

    private static double round1(double v) { return Math.round(v * 10.0) / 10.0; }
}