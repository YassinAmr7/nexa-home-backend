package com.nexahome.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nexahome.dto.NotificationDtos.NotificationDto;
import com.nexahome.entity.Alert;
import com.nexahome.entity.Membership;
import com.nexahome.entity.Notification;
import com.nexahome.enums.Role;
import com.nexahome.exception.NotFoundException;
import com.nexahome.repository.MembershipRepository;
import com.nexahome.repository.NotificationRepository;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notifications;
    private final MembershipRepository memberships;

    public NotificationService(NotificationRepository notifications, MembershipRepository memberships) {
        this.notifications = notifications;
        this.memberships = memberships;
    }

    public void notifyOwners(Alert alert) {
        send(alert, memberships.findByHouseholdId(alert.getHomeId()).stream()
                .filter(m -> m.getRole() == Role.OWNER)
                .toList());
    }

    public void notifyAll(Alert alert) {
        send(alert, memberships.findByHouseholdId(alert.getHomeId()));
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> list(String userId, boolean onlyUnread) {
        List<Notification> found = onlyUnread
                ? notifications.findByUserIdAndSeenFalseOrderByCreatedAtDesc(userId)
                : notifications.findByUserIdOrderByCreatedAtDesc(userId);
        return found.stream().map(NotificationDto::from).toList();
    }

    @Transactional
    public NotificationDto markRead(String userId, String notificationId) {
        Notification notification = notifications.findById(notificationId)
                .filter(n -> n.getUserId().equals(userId))
                .orElseThrow(() -> new NotFoundException("Notification", notificationId));
        notification.markSeen();
        return NotificationDto.from(notifications.save(notification));
    }

    private void send(Alert alert, List<Membership> recipients) {
        for (Membership member : recipients) {
            String userId = member.getUser().getId();
            if (!notifications.existsByUserIdAndAlertId(userId, alert.getId())) {
                notifications.save(new Notification(userId, alert));
                log.info("SMS sent to {}: {}", member.getUser().getName(), alert.getMessage());
            }
        }
    }
}
