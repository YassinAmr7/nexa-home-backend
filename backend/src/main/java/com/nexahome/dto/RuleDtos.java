package com.nexahome.dto;

import com.nexahome.entity.ActionSpec;
import com.nexahome.entity.ConditionSpec;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.enums.RuleResult;
import com.nexahome.enums.TriggerType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.DayOfWeek;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public final class RuleDtos {
    private RuleDtos() {}

    // SENSOR: deviceId, metric, operator, threshold
    // TIME: time (HH:mm) and days (empty = every day)
    // DEVICE_EVENT: deviceId and status
    public record TriggerBody(
            TriggerType type,
            String deviceId,
            String metric,
            String operator,
            Double threshold,
            DeviceStatus status,
            String time,
            Set<DayOfWeek> days) {
        public TriggerBody {
            type = type == null ? TriggerType.SENSOR : type;
            days = days == null ? Set.of() : days;
        }

        public TriggerBody(String deviceId, String metric, String operator, Double threshold) {
            this(TriggerType.SENSOR, deviceId, metric, operator, threshold, null, null, null);
        }
    }

    public record RuleExecutionDto(String ruleId, String ruleName, String cause, RuleResult result, String details,
                                   Instant firedAt) {}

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
