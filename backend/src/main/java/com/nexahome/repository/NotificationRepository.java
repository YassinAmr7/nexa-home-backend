package com.nexahome.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nexahome.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, String> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(String userId);

    List<Notification> findByUserIdAndSeenFalseOrderByCreatedAtDesc(String userId);

    List<Notification> findByHomeId(String homeId);

    boolean existsByUserIdAndAlertId(String userId, String alertId);
}
