package com.nexahome.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonFormat;

import com.nexahome.enums.Role;

public final class HouseholdDtos {
    private HouseholdDtos() {
    }

    public record CreateHouseholdRequest(@NotBlank @Size(max = 80) String name) {
    }

    public record RenameHouseholdRequest(@NotBlank @Size(max = 80) String name) {
    }

    public record HouseholdSummary(String id, String name, Role myRole, long memberCount) {
    }

    public record HouseholdDetail(String id, String name, Role myRole, List<MemberDto> members) {
    }

    public record MemberDto(String userId, String name, String email, Role role, GuestPermissionDto permissions) {
    }

    public record InviteMemberRequest(@NotBlank @Email String email, @NotNull Role role) {
    }

    public record ChangeRoleRequest(@NotNull Role role) {
    }

    public record GuestPermissionDto(
            @NotNull Set<String> roomIds,
            @NotNull Set<String> deviceIds,
            @NotNull Set<DayOfWeek> days,
            @JsonFormat(pattern = "HH:mm") LocalTime from,
            @JsonFormat(pattern = "HH:mm") LocalTime to) {
    }
}
