package com.nexahome.repository;

import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import com.nexahome.entity.DeviceStatusChange;

public interface DeviceStatusChangeRepository extends JpaRepository<DeviceStatusChange, Long> {
    List<DeviceStatusChange> findByDeviceIdOrderByIdDesc(String deviceId, Limit limit);

    @Transactional
    void deleteByDeviceId(String deviceId);
}
