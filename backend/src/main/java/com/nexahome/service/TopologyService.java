package com.nexahome.service;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.dto.TopologyDtos.*;
import com.nexahome.entity.DeviceGroup;
import com.nexahome.entity.Floor;
import com.nexahome.entity.Room;
import com.nexahome.enums.Role;
import com.nexahome.exception.NotFoundException;
import com.nexahome.repository.DeviceGroupRepository;
import com.nexahome.repository.FloorRepository;
import com.nexahome.repository.RoomRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class TopologyService {
    private final HouseholdService households;
    private final DeviceRegistry devices;
    private final FloorRepository floors;
    private final RoomRepository rooms;
    private final DeviceGroupRepository groups;

    public TopologyService(HouseholdService households, DeviceRegistry devices, FloorRepository floors,
                           RoomRepository rooms, DeviceGroupRepository groups) {
        this.households = households;
        this.devices = devices;
        this.floors = floors;
        this.rooms = rooms;
        this.groups = groups;
    }

    public List<FloorDto> list(String userId, String homeId) {
        households.requireMember(userId, homeId);
        return floors.findByHomeId(homeId).stream().map(f -> new FloorDto(f.getId(), f.getName(),
                rooms.findByFloorId(f.getId()).stream().map(r -> new RoomDto(r.getId(), r.getName(),
                        groups.findByRoomId(r.getId()).stream()
                                .map(g -> new GroupDto(g.getId(), g.getName(), g.getDeviceIds()))
                                .toList()))
                        .toList()))
                .toList();
    }

    public FloorDto addFloor(String userId, String homeId, String name) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        Floor floor = floors.save(new Floor(UUID.randomUUID().toString(), homeId, name));
        return new FloorDto(floor.getId(), floor.getName(), List.of());
    }

    public RoomDto addRoom(String userId, String homeId, String floorId, String name) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        if (floors.findByHomeId(homeId).stream().noneMatch(f -> f.getId().equals(floorId))) {
            throw new NotFoundException("Floor", floorId);
        }
        Room room = rooms.save(new Room(UUID.randomUUID().toString(), floorId, name));
        return new RoomDto(room.getId(), room.getName(), List.of());
    }

    public GroupDto addGroup(String userId, String homeId, String roomId, GroupRequest req) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        requireRoom(homeId, roomId);
        for (String deviceId : req.deviceIds()) {
            ManagedDevice device = devices.require(deviceId);
            boolean grouped = groups.findByRoomId(roomId).stream().anyMatch(g -> g.getDeviceIds().contains(deviceId));
            if (!homeId.equals(device.getHomeId()) || !roomId.equals(device.getRoomId()) || grouped) {
                throw new IllegalArgumentException(device.getName() + " is not a free device in this room");
            }
        }
        DeviceGroup group = groups.save(
                new DeviceGroup(UUID.randomUUID().toString(), roomId, req.name(), req.deviceIds()));
        return new GroupDto(group.getId(), group.getName(), group.getDeviceIds());
    }

    public void requireRoom(String homeId, String roomId) {
        boolean found = floors.findByHomeId(homeId).stream()
                .flatMap(f -> rooms.findByFloorId(f.getId()).stream())
                .anyMatch(r -> r.getId().equals(roomId));
        if (!found) throw new NotFoundException("Room", roomId);
    }
}
