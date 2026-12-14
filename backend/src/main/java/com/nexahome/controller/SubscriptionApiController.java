package com.nexahome.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nexahome.dto.SubscriptionDtos.SubscribeRequest;
import com.nexahome.dto.SubscriptionDtos.SubscriptionDto;
import com.nexahome.service.SubscriptionService;
import com.nexahome.util.CurrentUser;

@RestController
@RequestMapping("/api/v1/subscriptions")
public class SubscriptionApiController {
    private final SubscriptionService subscriptions;

    public SubscriptionApiController(SubscriptionService subscriptions) {
        this.subscriptions = subscriptions;
    }

    @GetMapping
    public List<SubscriptionDto> list(@AuthenticationPrincipal Jwt jwt) {
        return subscriptions.list(CurrentUser.id(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SubscriptionDto subscribe(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SubscribeRequest req) {
        return subscriptions.subscribe(CurrentUser.id(jwt), req.deviceId(), req.metric());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribe(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        subscriptions.unsubscribe(CurrentUser.id(jwt), id);
    }
}
