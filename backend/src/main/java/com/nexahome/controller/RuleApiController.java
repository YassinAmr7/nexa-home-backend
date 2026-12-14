
package com.nexahome.controller;

import com.nexahome.dto.RuleDtos.RuleExecutionDto;
import com.nexahome.dto.RuleDtos.RuleRequest;
import com.nexahome.dto.RuleDtos.RuleResponse;
import com.nexahome.service.RuleHistoryService;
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
    private final RuleHistoryService history;

    public RuleApiController(RuleService ruleService, RuleHistoryService history) {
        this.ruleService = ruleService;
        this.history = history;
    }

    @GetMapping("/homes/{homeId}/rules")
    public List<RuleResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String homeId) {

        return ruleService.list(CurrentUser.id(jwt), homeId);
    }

    @GetMapping("/homes/{homeId}/rule-history")
    public List<RuleExecutionDto> homeHistory(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String homeId,
            @RequestParam(defaultValue = "50") int limit) {
        return history.forHome(CurrentUser.id(jwt), homeId, limit);
    }

    @GetMapping("/rules/{ruleId}/history")
    public List<RuleExecutionDto> ruleHistory(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String ruleId,
            @RequestParam(defaultValue = "50") int limit) {
        return history.forRule(CurrentUser.id(jwt), ruleId, limit);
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
