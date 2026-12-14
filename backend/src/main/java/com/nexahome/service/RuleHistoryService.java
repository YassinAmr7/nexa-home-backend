package com.nexahome.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

import com.nexahome.builder.RuleEngine;
import com.nexahome.builder.RuleRun;
import com.nexahome.dto.RuleDtos.RuleExecutionDto;
import com.nexahome.entity.RuleEntity;
import com.nexahome.entity.RuleExecution;
import com.nexahome.enums.RuleResult;
import com.nexahome.exception.NotFoundException;
import com.nexahome.repository.RuleExecutionRepository;
import com.nexahome.repository.RuleRepository;

@Service
public class RuleHistoryService {
    private static final int MAX_HISTORY = 200;

    private final RuleExecutionRepository executions;
    private final RuleRepository rules;
    private final HouseholdService households;

    public RuleHistoryService(RuleExecutionRepository executions, RuleRepository rules, HouseholdService households,
                              RuleEngine engine) {
        this.executions = executions;
        this.rules = rules;
        this.households = households;
        engine.setRunListener(this::save);
    }

    public List<RuleExecutionDto> forHome(String userId, String homeId, int limit) {
        households.requireMember(userId, homeId);
        return toDtos(executions.findByHomeIdOrderByIdDesc(homeId, checked(limit)));
    }

    public List<RuleExecutionDto> forRule(String userId, String ruleId, int limit) {
        RuleEntity rule = rules.findById(ruleId).orElseThrow(() -> new NotFoundException("Rule", ruleId));
        households.requireMember(userId, rule.getHomeId());
        return toDtos(executions.findByRuleIdOrderByIdDesc(ruleId, checked(limit)));
    }

    private void save(RuleRun run) {
        RuleResult result = RuleResult.PARTIAL;
        if (run.failed().isEmpty()) {
            result = RuleResult.SUCCESS;
        } else if (run.done().isEmpty()) {
            result = RuleResult.FAILED;
        }
        List<String> details = new ArrayList<>(run.done());
        run.failed().forEach(f -> details.add("FAILED: " + f));
        executions.save(new RuleExecution(run.ruleId(), run.ruleName(), run.homeId(), run.cause(), result,
                String.join("; ", details), run.at()));
    }

    private static Limit checked(int limit) {
        if (limit < 1 || limit > MAX_HISTORY) {
            throw new IllegalArgumentException("limit must be 1-" + MAX_HISTORY);
        }
        return Limit.of(limit);
    }

    private static List<RuleExecutionDto> toDtos(List<RuleExecution> found) {
        return found.stream()
                .map(e -> new RuleExecutionDto(e.getRuleId(), e.getRuleName(), e.getCause(), e.getResult(),
                        e.getDetails(), e.getFiredAt()))
                .toList();
    }
}
