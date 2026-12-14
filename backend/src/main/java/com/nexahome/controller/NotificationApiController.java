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

import com.nexahome.dto.NotificationDtos.NotificationDto;
import com.nexahome.service.NotificationService;
import com.nexahome.util.CurrentUser;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationApiController {
    private final NotificationService notifications;

    public NotificationApiController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    public List<NotificationDto> list(@AuthenticationPrincipal Jwt jwt,
                                      @RequestParam(defaultValue = "false") boolean onlyUnread) {
        return notifications.list(CurrentUser.id(jwt), onlyUnread);
    }

    @PostMapping("/{notificationId}/read")
    public NotificationDto markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable String notificationId) {
        return notifications.markRead(CurrentUser.id(jwt), notificationId);
    }
}
