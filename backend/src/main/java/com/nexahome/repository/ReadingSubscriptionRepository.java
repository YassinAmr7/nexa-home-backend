package com.nexahome.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import com.nexahome.entity.ReadingSubscription;

public interface ReadingSubscriptionRepository extends JpaRepository<ReadingSubscription, String> {
    List<ReadingSubscription> findByUserId(String userId);

    List<ReadingSubscription> findByDeviceId(String deviceId);

    @Transactional
    void deleteByDeviceId(String deviceId);
}
