package com.nexahome.repository;

import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import com.nexahome.entity.RuleExecution;

public interface RuleExecutionRepository extends JpaRepository<RuleExecution, Long> {
    List<RuleExecution> findByHomeIdOrderByIdDesc(String homeId, Limit limit);

    List<RuleExecution> findByRuleIdOrderByIdDesc(String ruleId, Limit limit);

    List<RuleExecution> findByHomeId(String homeId);
}
