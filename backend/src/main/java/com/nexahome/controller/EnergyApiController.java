package com.nexahome.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.nexahome.dto.EnergyDtos.PolicyDto;
import com.nexahome.dto.EnergyDtos.PolicyEstimate;
import com.nexahome.dto.EnergyDtos.SetPolicyRequest;
import com.nexahome.dto.EnergyDtos.TopConsumersDto;
import com.nexahome.dto.EnergyDtos.DailyKwhDto;
import com.nexahome.energy.EnergyHistory;
import com.nexahome.energy.EnergyManager;
import com.nexahome.util.CurrentUser;

@RestController
@RequestMapping("/api/v1/homes/{homeId}/energy")
public class EnergyApiController {
    private final EnergyManager energy;
    private final EnergyHistory history;

    public EnergyApiController(EnergyManager energy, EnergyHistory history) {
        this.energy = energy;
        this.history = history;
    }

    @GetMapping("/policy")
    public PolicyDto policy(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId) {
        return new PolicyDto(energy.getPolicy(CurrentUser.id(jwt), homeId).getName(), energy.availablePolicies());
    }

    @PutMapping("/policy")
    public PolicyDto setPolicy(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                               @Valid @RequestBody SetPolicyRequest req) {
        String active = energy.setPolicy(CurrentUser.id(jwt), homeId, req.policy()).getName();
        return new PolicyDto(active, energy.availablePolicies());
    }

    @GetMapping("/compare")
    public List<PolicyEstimate> compare(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId) {
        return energy.compare(CurrentUser.id(jwt), homeId);
    }

    @GetMapping("/top-consumers")
    public TopConsumersDto topConsumers(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId) {
        return energy.topConsumers(CurrentUser.id(jwt), homeId);
    }

    @GetMapping("/daily")
    public List<DailyKwhDto> daily(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                                   @RequestParam(defaultValue = "7") int days) {
        return history.lastDays(CurrentUser.id(jwt), homeId, days);
    }
}
