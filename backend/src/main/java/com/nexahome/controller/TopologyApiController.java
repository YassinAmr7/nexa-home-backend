package com.nexahome.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import com.nexahome.dto.TopologyDtos.*;
import com.nexahome.service.TopologyService;
import com.nexahome.util.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/homes/{homeId}")
public class TopologyApiController {
    private final TopologyService topology;

    public TopologyApiController(TopologyService topology) { this.topology = topology; }

    @GetMapping("/floors")
    public List<FloorDto> list(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId) {
        return topology.list(CurrentUser.id(jwt), homeId);
    }

    @PostMapping("/floors")
    public FloorDto addFloor(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                             @Valid @RequestBody NameRequest req) {
        return topology.addFloor(CurrentUser.id(jwt), homeId, req.name());
    }

    @PostMapping("/floors/{floorId}/rooms")
    public RoomDto addRoom(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                           @PathVariable String floorId, @Valid @RequestBody NameRequest req) {
        return topology.addRoom(CurrentUser.id(jwt), homeId, floorId, req.name());
    }

    @PostMapping("/rooms/{roomId}/groups")
    public GroupDto addGroup(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                             @PathVariable String roomId, @Valid @RequestBody GroupRequest req) {
        return topology.addGroup(CurrentUser.id(jwt), homeId, roomId, req);
    }

    @DeleteMapping("/groups/{groupId}/devices/{deviceId}")
    public void removeFromGroup(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                                @PathVariable String groupId, @PathVariable String deviceId) {
        topology.removeFromGroup(CurrentUser.id(jwt), homeId, groupId, deviceId);
    }
}
