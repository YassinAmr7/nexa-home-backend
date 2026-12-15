package com.nexahome.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import com.nexahome.enums.DeviceStatus;
import java.util.List;
import java.util.Set;

public final class TopologyDtos {
    private TopologyDtos() { }

    public record NameRequest(@NotBlank String name) { }

    public record GroupRequest(@NotBlank String name, @NotEmpty Set<String> deviceIds, String parentGroupId) {
        public GroupRequest(String name, Set<String> deviceIds) {
            this(name, deviceIds, null);
        }
    }

    public record GroupDto(String id, String name, Set<String> deviceIds, String parentGroupId) {
        public GroupDto(String id, String name, Set<String> deviceIds) {
            this(id, name, deviceIds, null);
        }
    }

    public record RoomDto(String id, String name, List<GroupDto> groups) { }
    public record FloorDto(String id, String name, List<RoomDto> rooms) { }

    /**
     * One node of the Composite tree. type is HOME, FLOOR, ROOM, GROUP or DEVICE.
     * powerWatts is the sum of everything below the node; status is only set for DEVICE nodes.
     */
    public record TreeNodeDto(String id, String type, String name, double powerWatts, int deviceCount,
                              DeviceStatus status, List<TreeNodeDto> children) { }
}