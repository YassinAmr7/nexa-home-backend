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
    public record SceneDto(String id, String name, int steps) { }
}
