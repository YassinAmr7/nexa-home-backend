package com.nexahome.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.nexahome.dto.AlertDtos.AlertDto;
import com.nexahome.service.AlertService;
import com.nexahome.util.CurrentUser;

@RestController
@RequestMapping("/api/v1/homes/{homeId}/alerts")
public class AlertApiController {
    private final AlertService alerts;

    public AlertApiController(AlertService alerts) {
        this.alerts = alerts;
    }

    @GetMapping
    public List<AlertDto> list(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                               @RequestParam(defaultValue = "false") boolean onlyOpen) {
        return alerts.list(CurrentUser.id(jwt), homeId, onlyOpen);
    }

    @PostMapping("/{alertId}/acknowledge")
    public AlertDto acknowledge(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                                @PathVariable String alertId) {
        return alerts.acknowledge(CurrentUser.id(jwt), homeId, alertId);
    }

    @PostMapping("/{alertId}/resolve")
    public AlertDto resolve(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                            @PathVariable String alertId) {
        return alerts.resolve(CurrentUser.id(jwt), homeId, alertId);
    }
}
