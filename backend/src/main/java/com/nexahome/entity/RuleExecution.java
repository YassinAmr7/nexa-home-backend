package com.nexahome.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.nexahome.enums.RuleResult;

@Entity
@Table(name = "rule_execution")
public class RuleExecution {
    private static final int MAX_DETAILS = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String ruleId;

    @Column(nullable = false)
    private String ruleName;

    @Column(nullable = false)
    private String homeId;

    private String cause;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RuleResult result;

    @Column(length = MAX_DETAILS)
    private String details;

    @Column(nullable = false)
    private Instant firedAt;

    protected RuleExecution() {
    }

    public RuleExecution(String ruleId, String ruleName, String homeId, String cause, RuleResult result,
                         String details, Instant firedAt) {
        this.ruleId = ruleId;
        this.ruleName = ruleName;
        this.homeId = homeId;
        this.cause = cause;
        this.result = result;
        this.details = details.length() > MAX_DETAILS ? details.substring(0, MAX_DETAILS) : details;
        this.firedAt = firedAt;
    }

    public String getRuleId() {
        return ruleId;
    }

    public String getRuleName() {
        return ruleName;
    }

    public String getCause() {
        return cause;
    }

    public RuleResult getResult() {
        return result;
    }

    public String getDetails() {
        return details;
    }

    public Instant getFiredAt() {
        return firedAt;
    }
}
