
package com.nexahome.controller;

import com.nexahome.dto.RuleDtos.RuleRequest;
import com.nexahome.dto.RuleDtos.RuleResponse;
import com.nexahome.service.RuleService;
import com.nexahome.util.CurrentUser;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class RuleApiController {

    private final RuleService ruleService;

    public RuleApiController(RuleService ruleService) {
        this.ruleService = ruleService;
    }

    @GetMapping("/homes/{homeId}/rules")
    public List<RuleResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String homeId) {

        return ruleService.list(CurrentUser.id(jwt), homeId);
    }

    @PostMapping("/homes/{homeId}/rules")
    @ResponseStatus(HttpStatus.CREATED)
    public RuleResponse create(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String homeId,
            @Valid @RequestBody RuleRequest req) {

        return ruleService.create(CurrentUser.id(jwt), homeId, req);
    }

    @PutMapping("/rules/{ruleId}")
    public RuleResponse update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String ruleId,
            @Valid @RequestBody RuleRequest req) {

        return ruleService.update(CurrentUser.id(jwt), ruleId, req);
    }

    @PatchMapping("/rules/{ruleId}/enabled")
    public RuleResponse setEnabled(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String ruleId,
            @RequestParam boolean enabled) {

        return ruleService.setEnabled(
                CurrentUser.id(jwt), ruleId, enabled);
    }

    @DeleteMapping("/rules/{ruleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String ruleId) {

        ruleService.delete(CurrentUser.id(jwt), ruleId);
    }
}