package com.nexahome.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nexahome.entity.DeviceEntity;

public interface DeviceRepository extends JpaRepository<DeviceEntity, String> {
}
