package com.nexahome.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nexahome.dto.HouseholdDtos.ChangeRoleRequest;
import com.nexahome.dto.HouseholdDtos.CreateHouseholdRequest;
import com.nexahome.dto.HouseholdDtos.GuestPermissionDto;
import com.nexahome.dto.HouseholdDtos.HouseholdDetail;
import com.nexahome.dto.HouseholdDtos.HouseholdSummary;
import com.nexahome.dto.HouseholdDtos.InviteMemberRequest;
import com.nexahome.dto.HouseholdDtos.MemberDto;
import com.nexahome.dto.HouseholdDtos.RenameHouseholdRequest;
import com.nexahome.service.HouseholdRemovalService;
import com.nexahome.service.HouseholdService;
import com.nexahome.util.CurrentUser;

@RestController
@RequestMapping("/api/v1/households")
public class HouseholdApiController {
    private final HouseholdService householdService;
    private final HouseholdRemovalService removalService;

    public HouseholdApiController(HouseholdService householdService, HouseholdRemovalService removalService) {
        this.householdService = householdService;
        this.removalService = removalService;
    }

    @GetMapping
    public List<HouseholdSummary> list(@AuthenticationPrincipal Jwt jwt) {
        return householdService.listForUser(CurrentUser.id(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HouseholdSummary create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateHouseholdRequest req) {
        return householdService.create(CurrentUser.id(jwt), req.name());
    }

    @GetMapping("/{id}")
    public HouseholdDetail get(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return householdService.get(CurrentUser.id(jwt), id);
    }

    @PatchMapping("/{id}")
    public HouseholdSummary rename(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                   @Valid @RequestBody RenameHouseholdRequest req) {
        return householdService.rename(CurrentUser.id(jwt), id, req.name());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        removalService.delete(CurrentUser.id(jwt), id);
    }

    @PostMapping("/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public MemberDto invite(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                            @Valid @RequestBody InviteMemberRequest req) {
        return householdService.invite(CurrentUser.id(jwt), id, req.email(), req.role());
    }

    @PatchMapping("/{id}/members/{uid}/role")
    public MemberDto changeRole(@AuthenticationPrincipal Jwt jwt, @PathVariable String id, @PathVariable String uid,
                                @Valid @RequestBody ChangeRoleRequest req) {
        return householdService.changeRole(CurrentUser.id(jwt), id, uid, req.role());
    }

    @PutMapping("/{id}/members/{uid}/permissions")
    public MemberDto setPermissions(@AuthenticationPrincipal Jwt jwt, @PathVariable String id, @PathVariable String uid,
                                    @Valid @RequestBody GuestPermissionDto req) {
        return householdService.setGuestPermissions(CurrentUser.id(jwt), id, uid, req);
    }

    @DeleteMapping("/{id}/members/{uid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal Jwt jwt, @PathVariable String id, @PathVariable String uid) {
        householdService.removeMember(CurrentUser.id(jwt), id, uid);
    }
}
