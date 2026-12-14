package com.nexahome.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nexahome.entity.Floor;
import com.nexahome.entity.Room;
import com.nexahome.enums.Role;
import com.nexahome.repository.AlertRepository;
import com.nexahome.repository.DeviceGroupRepository;
import com.nexahome.repository.FloorRepository;
import com.nexahome.repository.HouseholdRepository;
import com.nexahome.repository.MembershipRepository;
import com.nexahome.repository.RoomRepository;
import com.nexahome.repository.SceneRepository;

// Deletes a household together with everything that belongs to it
@Service
public class HouseholdRemovalService {
    private final HouseholdService householdService;
    private final DeviceRegistry devices;
    private final HouseholdRepository households;
    private final MembershipRepository memberships;
    private final FloorRepository floors;
    private final RoomRepository rooms;
    private final DeviceGroupRepository groups;
    private final SceneRepository scenes;
    private final AlertRepository alerts;

    public HouseholdRemovalService(HouseholdService householdService, DeviceRegistry devices,
                                   HouseholdRepository households, MembershipRepository memberships,
                                   FloorRepository floors, RoomRepository rooms, DeviceGroupRepository groups,
                                   SceneRepository scenes, AlertRepository alerts) {
        this.householdService = householdService;
        this.devices = devices;
        this.households = households;
        this.memberships = memberships;
        this.floors = floors;
        this.rooms = rooms;
        this.groups = groups;
        this.scenes = scenes;
        this.alerts = alerts;
    }

    @Transactional
    public void delete(String userId, String householdId) {
        householdService.requireRole(userId, householdId, Role.OWNER);

        for (Floor floor : floors.findByHomeId(householdId)) {
            for (Room room : rooms.findByFloorId(floor.getId())) {
                groups.deleteAll(groups.findByRoomId(room.getId()));
                rooms.delete(room);
            }
            floors.delete(floor);
        }
        scenes.deleteAll(scenes.findByHomeId(householdId));
        alerts.deleteAll(alerts.findByHomeIdOrderByCreatedAtDesc(householdId));
        memberships.deleteAll(memberships.findByHouseholdId(householdId));
        households.deleteById(householdId);
        households.flush();

        // last, because this also drops the live objects from memory
        devices.listByHome(householdId).forEach(d -> devices.remove(d.getId()));
    }
}
