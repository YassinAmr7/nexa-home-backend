package com.nexahome.dto;

import com.nexahome.entity.SceneStep;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public final class SceneDtos {
    private SceneDtos() { }

    public record StepRequest(@NotBlank String deviceId, @NotNull SceneStep.Action action,
                              String settingKey, String settingValue) { }
    public record SceneRequest(@NotBlank String name, @NotEmpty List<@Valid StepRequest> steps) { }
    public record SceneDto(String id, String name, int steps) { }
    public record StepDto(String deviceId, SceneStep.Action action, String settingKey, String settingValue) { }
    public record SceneDetailDto(String id, String name, List<StepDto> steps) { }
    /** undone is false when there was nothing to undo or redo; command says what was undone or redone. */
    public record UndoResult(boolean undone, String command) { }
    public record HistoryDto(String command, String userId, Instant at) { }
}
