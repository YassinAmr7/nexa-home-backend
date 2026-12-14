package com.nexahome.dto;
import com.nexahome.dto.DeviceDtos.DeviceDto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.Set;

public final class TopologyDtos {
    private TopologyDtos() { }

    public record NameRequest(@NotBlank String name) { }
    public record GroupRequest(@NotBlank String name, @NotNull Set<String> deviceIds, String parentGroupId) { }
    public record GroupDto(String id, String name, String parentId, Set<String> deviceIds) { }
    public record RoomDto(String id, String name, double totalWatts, List<DeviceDto> devices,
                          List<GroupDto> groups) { }
    public record FloorDto(String id, String name, double totalWatts, List<RoomDto> rooms) { }
}
