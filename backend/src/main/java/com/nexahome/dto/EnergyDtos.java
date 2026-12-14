package com.nexahome.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.NotBlank;

public final class EnergyDtos {
    private EnergyDtos() {
    }

    public record PolicyDto(String active, List<String> available) {
    }

    public record SetPolicyRequest(@NotBlank String policy) {
    }

    public record PolicyEstimate(String policy, double dailyKwh, double dailyCostEgp, double savedKwh,
                                 double savedEgp) {
    }

    public record ConsumerDto(String deviceId, String name, double watts) {
    }

    public record TopConsumersDto(double totalWatts, List<ConsumerDto> consumers) {
    }

    public record DailyKwhDto(LocalDate date, double kwh, double costEgp) {
    }
}
