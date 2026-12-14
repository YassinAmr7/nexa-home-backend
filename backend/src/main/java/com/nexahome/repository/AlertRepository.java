package com.nexahome.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nexahome.entity.Alert;

public interface AlertRepository extends JpaRepository<Alert, String> {
    List<Alert> findByHomeIdOrderByCreatedAtDesc(String homeId);

    List<Alert> findByHomeIdAndAcknowledgedFalseOrderByCreatedAtDesc(String homeId);
}
