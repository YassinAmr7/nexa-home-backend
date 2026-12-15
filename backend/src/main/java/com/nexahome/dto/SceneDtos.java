package com.nexahome.dto;

import com.nexahome.entity.SceneStep;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public final class SceneDtos {
    private SceneDtos() { }

    public record StepRequest(@NotBlank String deviceId, @NotNull SceneStep.Action action,
                              String settingKey, String settingValue) { }
    public record SceneRequest(@NotBlank String name, @NotEmpty List<@Valid StepRequest> steps) { }
    public record StepDto(String deviceId, SceneStep.Action action, String settingKey, String settingValue) {
        public static StepDto of(SceneStep s) {
            return new StepDto(s.getDeviceId(), s.getAction(), s.getSettingKey(), s.getSettingValue());
        }
    }
    // `steps` is the count (kept for existing clients); `stepList` holds the steps in run order.
    public record SceneDto(String id, String name, int steps, List<StepDto> stepList) {
        public static SceneDto of(String id, String name, List<SceneStep> steps) {
            return new SceneDto(id, name, steps.size(), steps.stream().map(StepDto::of).toList());
        }
    }
}
