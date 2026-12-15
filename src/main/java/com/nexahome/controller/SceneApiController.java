package com.nexahome.controller;

import com.nexahome.dto.SceneDtos.*;
import com.nexahome.service.SceneService;
import com.nexahome.util.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/homes/{homeId}")
public class SceneApiController {
    private final SceneService scenes;

    public SceneApiController(SceneService scenes) { this.scenes = scenes; }

    @GetMapping("/scenes")
    public List<SceneDto> list(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId) {
        return scenes.list(CurrentUser.id(jwt), homeId);
    }

    @GetMapping("/scenes/{sceneId}")
    public SceneDetailDto get(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                              @PathVariable String sceneId) {
        return scenes.get(CurrentUser.id(jwt), homeId, sceneId);
    }

    @PostMapping("/scenes")
    @ResponseStatus(HttpStatus.CREATED)
    public SceneDto create(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                           @Valid @RequestBody SceneRequest req) {
        return scenes.create(CurrentUser.id(jwt), homeId, req);
    }

    @DeleteMapping("/scenes/{sceneId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId, @PathVariable String sceneId) {
        scenes.delete(CurrentUser.id(jwt), homeId, sceneId);
    }

    @PostMapping("/scenes/{sceneId}/run")
    public void run(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId, @PathVariable String sceneId) {
        scenes.run(CurrentUser.id(jwt), homeId, sceneId);
    }

    @PostMapping("/scenes/good-night")
    public void goodNight(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId) {
        scenes.goodNight(CurrentUser.id(jwt), homeId);
    }

    @PostMapping("/areas/{areaId}/off")
    public void areaOff(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                        @PathVariable String areaId) {
        scenes.areaOff(CurrentUser.id(jwt), homeId, areaId);
    }

    @PostMapping("/areas/{areaId}/on")
    public void areaOn(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                       @PathVariable String areaId) {
        scenes.areaOn(CurrentUser.id(jwt), homeId, areaId);
    }

    @PostMapping("/undo")
    public UndoResult undo(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId) {
        return scenes.undo(CurrentUser.id(jwt), homeId);
    }

    @PostMapping("/redo")
    public UndoResult redo(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId) {
        return scenes.redo(CurrentUser.id(jwt), homeId);
    }

    @GetMapping("/history")
    public List<HistoryDto> history(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId) {
        return scenes.history(CurrentUser.id(jwt), homeId);
    }
}
