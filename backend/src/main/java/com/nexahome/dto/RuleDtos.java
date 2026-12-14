package com.nexahome.dto;

import com.nexahome.entity.ActionSpec;
import com.nexahome.entity.ConditionSpec;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;

public final class RuleDtos {
    private RuleDtos() {}

    public record TriggerBody(
            @NotBlank String deviceId,
            @NotBlank String metric,
            @NotBlank String operator,
            @NotNull Double threshold) {}

    public record RuleRequest(
            @NotBlank String name,
            @NotNull @Valid TriggerBody trigger,
            List<@NotNull @Valid ConditionSpec> conditions,
            @NotEmpty List<@NotNull @Valid ActionSpec> actions,
            @PositiveOrZero Long cooldownSeconds,
            Boolean enabled) {}

    public record RuleResponse(String id, String homeId, String name, boolean enabled,
                               long cooldownSeconds, TriggerBody trigger,
                               List<ConditionSpec> conditions, List<ActionSpec> actions) {}
}