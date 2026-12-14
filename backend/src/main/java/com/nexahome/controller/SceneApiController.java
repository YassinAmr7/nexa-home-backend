package com.nexahome.controller;

import com.nexahome.dto.SceneDtos.*;
import com.nexahome.service.SceneService;
import com.nexahome.util.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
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

    @PostMapping("/scenes")
    public SceneDto create(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                           @Valid @RequestBody SceneRequest req) {
        return scenes.create(CurrentUser.id(jwt), homeId, req);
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

    @PostMapping("/undo")
    public Map<String, Boolean> undo(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId) {
        return Map.of("undone", scenes.undo(CurrentUser.id(jwt), homeId));
    }
}
