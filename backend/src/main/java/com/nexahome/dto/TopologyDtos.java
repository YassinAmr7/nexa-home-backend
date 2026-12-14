package com.nexahome.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.Set;

public final class TopologyDtos {
    private TopologyDtos() { }

    public record NameRequest(@NotBlank String name) { }
    public record GroupRequest(@NotBlank String name, @NotEmpty Set<String> deviceIds) { }
    public record GroupDto(String id, String name, Set<String> deviceIds) { }
    public record RoomDto(String id, String name, List<GroupDto> groups) { }
    public record FloorDto(String id, String name, List<RoomDto> rooms) { }
}
