package com.nexahome.controller;

import com.nexahome.dto.TopologyDtos.*;
import com.nexahome.service.TopologyService;
import com.nexahome.util.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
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

    /** The Composite tree with power summed at every level. */
    @GetMapping("/tree")
    public TreeNodeDto tree(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId) {
        return topology.tree(CurrentUser.id(jwt), homeId);
    }

    @PostMapping("/floors")
    public FloorDto addFloor(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                             @Valid @RequestBody NameRequest req) {
        return topology.addFloor(CurrentUser.id(jwt), homeId, req.name());
    }

    @PatchMapping("/floors/{floorId}")
    public FloorDto renameFloor(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                                @PathVariable String floorId, @Valid @RequestBody NameRequest req) {
        return topology.renameFloor(CurrentUser.id(jwt), homeId, floorId, req.name());
    }

    @DeleteMapping("/floors/{floorId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFloor(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                            @PathVariable String floorId) {
        topology.deleteFloor(CurrentUser.id(jwt), homeId, floorId);
    }

    @PostMapping("/floors/{floorId}/rooms")
    public RoomDto addRoom(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                           @PathVariable String floorId, @Valid @RequestBody NameRequest req) {
        return topology.addRoom(CurrentUser.id(jwt), homeId, floorId, req.name());
    }

    @PatchMapping("/rooms/{roomId}")
    public RoomDto renameRoom(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                              @PathVariable String roomId, @Valid @RequestBody NameRequest req) {
        return topology.renameRoom(CurrentUser.id(jwt), homeId, roomId, req.name());
    }

    @DeleteMapping("/rooms/{roomId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRoom(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                           @PathVariable String roomId) {
        topology.deleteRoom(CurrentUser.id(jwt), homeId, roomId);
    }

    @PostMapping("/rooms/{roomId}/groups")
    public GroupDto addGroup(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                             @PathVariable String roomId, @Valid @RequestBody GroupRequest req) {
        return topology.addGroup(CurrentUser.id(jwt), homeId, roomId, req);
    }

    @PutMapping("/groups/{groupId}")
    public GroupDto updateGroup(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                                @PathVariable String groupId, @Valid @RequestBody GroupRequest req) {
        return topology.updateGroup(CurrentUser.id(jwt), homeId, groupId, req);
    }

    @DeleteMapping("/groups/{groupId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGroup(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                            @PathVariable String groupId) {
        topology.deleteGroup(CurrentUser.id(jwt), homeId, groupId);
    }
}
