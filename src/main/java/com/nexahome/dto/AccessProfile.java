package com.nexahome.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

import com.nexahome.enums.Role;

public record AccessProfile(
        String userId,
        String householdId,
        Role role,
        Set<String> roomIds,
        Set<String> deviceIds,
        Set<DayOfWeek> days,
        LocalTime windowStart,
        LocalTime windowEnd) {
}
