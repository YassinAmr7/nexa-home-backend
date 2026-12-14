package com.nexahome.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nexahome.entity.Alert;
import com.nexahome.enums.AlertSeverity;

public interface AlertRepository extends JpaRepository<Alert, String> {
    List<Alert> findByHomeIdOrderByCreatedAtDesc(String homeId);

    List<Alert> findByHomeIdAndAcknowledgedFalseAndResolvedFalseOrderByCreatedAtDesc(String homeId);

    List<Alert> findByDeviceIdAndResolvedFalse(String deviceId);

    List<Alert> findBySeverityAndEscalatedFalseAndAcknowledgedFalseAndResolvedFalseAndCreatedAtBefore(
            AlertSeverity severity, Instant createdBefore);
}
