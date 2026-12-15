package com.nexahome.repository;

import com.nexahome.entity.DeviceGroup;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceGroupRepository extends JpaRepository<DeviceGroup, String> {
    List<DeviceGroup> findByRoomId(String roomId);
    List<DeviceGroup> findByParentGroupId(String parentGroupId);
}
