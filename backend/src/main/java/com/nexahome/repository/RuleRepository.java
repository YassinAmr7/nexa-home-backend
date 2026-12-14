package com.nexahome.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.nexahome.entity.RuleEntity;

public interface RuleRepository extends JpaRepository<RuleEntity, String> {
    List<RuleEntity> findByHomeId(String homeId);
}