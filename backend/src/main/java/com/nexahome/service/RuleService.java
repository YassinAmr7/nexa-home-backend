
package com.nexahome.service;

import com.nexahome.builder.*;
import com.nexahome.dto.RuleDtos.*;
import com.nexahome.entity.*;
import com.nexahome.enums.Role;
import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.TriggerType;
import com.nexahome.exception.NotFoundException;
import com.nexahome.repository.RuleRepository;
import com.nexahome.enums.Operator;

import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class RuleService {

    private static final Logger log = LoggerFactory.getLogger(RuleService.class);

    private final RuleRepository repository;
    private final RuleEngine engine;
    private final DeviceRegistry devices;
    private final HouseholdService households;

    public RuleService(
            RuleRepository repository,
            RuleEngine engine,
            DeviceRegistry devices,
            HouseholdService households) {

        this.repository = repository;
        this.engine = engine;
        this.devices = devices;
        this.households = households;
    }

    // Load persisted rules after all singleton services (especially DeviceRegistry) are initialized,
    // and before CommandLineRunner seeders execute.
    @EventListener(ApplicationStartedEvent.class)
    public void loadSavedRules() {
        for (RuleEntity entity : repository.findAll()) {
            try {
                engine.replaceRule(toRule(entity));
            } catch (RuntimeException ex) {
                log.error("Skipping invalid persisted rule {}", entity.getId(), ex);
            }
        }
    }

    private void updateEngineAfterCommit(Runnable operation) {
        if (TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    operation.run();
                }
            });
        } else {
            operation.run();
        }
    }

    // Create Rule: OWNER and MEMBER only
    @Transactional
    public RuleResponse create(
            String userId,
            String homeId,
            RuleRequest req) {

        households.requireRole(
                userId,
                homeId,
                Role.OWNER,
                Role.MEMBER
        );
        validateRequest(homeId, req);

        RuleEntity e = new RuleEntity();

        e.setId(UUID.randomUUID().toString());
        e.setHomeId(homeId);

        apply(e, req);

        Rule rule = toRule(e);

        repository.save(e);
        updateEngineAfterCommit(() -> engine.addRule(rule));

        return toResponse(e);
    }

    // List Rules: all household members, including GUEST
    @Transactional(readOnly = true)
    public List<RuleResponse> list(
            String userId,
            String homeId) {

        households.requireMember(userId, homeId);

        return repository.findByHomeId(homeId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Update Rule: OWNER and MEMBER only
    @Transactional
    public RuleResponse update(
            String userId,
            String ruleId,
            RuleRequest req) {

        RuleEntity e = find(userId, ruleId);
        validateRequest(e.getHomeId(), req);

        apply(e, req);

        Rule rule = toRule(e);

        repository.save(e);
        updateEngineAfterCommit(() -> engine.replaceRule(rule));

        return toResponse(e);
    }

    // Enable / Disable Rule: OWNER and MEMBER only
    @Transactional
    public RuleResponse setEnabled(
            String userId,
            String ruleId,
            boolean enabled) {

        RuleEntity e = find(userId, ruleId);

        e.setEnabled(enabled);

        Rule updatedRule = toRule(e);
        repository.save(e);
        updateEngineAfterCommit(() -> engine.replaceRule(updatedRule));

        return toResponse(e);
    }

    // Delete Rule: OWNER and MEMBER only
    @Transactional
    public void delete(
            String userId,
            String ruleId) {

        RuleEntity e = find(userId, ruleId);

        repository.delete(e);
        updateEngineAfterCommit(() -> engine.removeRule(ruleId));
    }

    // Used by update, setEnabled and delete
    private RuleEntity find(
            String userId,
            String ruleId) {

        RuleEntity e = repository.findById(ruleId)
                .orElseThrow(() ->
                        new NotFoundException("Rule",ruleId));

        households.requireRole(
                userId,
                e.getHomeId(),
                Role.OWNER,
                Role.MEMBER
        );

        return e;
    }

    private void validateRequest(String homeId, RuleRequest request) {
        if (request == null) throw new IllegalArgumentException("Rule request is required");
        requireText(request.name(), "Rule name");
        if (request.trigger() == null) throw new IllegalArgumentException("Rule trigger is required");
        validateTrigger(homeId, request.trigger());

        if (request.cooldownSeconds() != null && request.cooldownSeconds() < 0) {
            throw new IllegalArgumentException("Cooldown cannot be negative");
        }

        if (request.conditions() != null) {
            for (ConditionSpec condition : request.conditions()) {
                if (condition == null) throw new IllegalArgumentException("Condition cannot be null");
                requireText(condition.getType(), "Condition type");
                switch (condition.getType()) {
                    case "STATE" -> {
                        validateDeviceInHome(condition.getDeviceId(), homeId, "STATE condition");
                        requireText(condition.getMetric(), "STATE condition metric");
                        requireOperator(condition.getOperator(), "STATE condition");
                        requireFinite(condition.getValue(), "STATE condition value");
                    }
                    case "HEALTHY" -> validateDeviceInHome(condition.getDeviceId(), homeId, "HEALTHY condition");
                    case "TIME_RANGE" -> {
                        try {
                            LocalTime.parse(condition.getFromTime());
                            LocalTime.parse(condition.getToTime());
                        } catch (RuntimeException ex) {
                            throw new IllegalArgumentException("TIME_RANGE requires valid fromTime and toTime (HH:mm)");
                        }
                    }
                    case "RECENT_MOTION" -> {
                        validateDeviceInHome(condition.getDeviceId(), homeId, "RECENT_MOTION condition");
                        if (devices.require(condition.getDeviceId()).getKind() != DeviceKind.SENSOR) {
                            throw new IllegalArgumentException("RECENT_MOTION device must be a sensor");
                        }
                        if (condition.getWindowSeconds() == null || condition.getWindowSeconds() <= 0) {
                            throw new IllegalArgumentException("Recent motion window must be positive");
                        }
                        if (condition.getExpectRecent() == null) {
                            throw new IllegalArgumentException("RECENT_MOTION requires expectRecent");
                        }
                    }
                    case "TOTAL_POWER" -> {
                        requireOperator(condition.getOperator(), "TOTAL_POWER condition");
                        requireFinite(condition.getValue(), "TOTAL_POWER condition value");
                    }
                    default -> throw new IllegalArgumentException("Unknown condition type: " + condition.getType());
                }
            }
        }

        if (request.actions() == null || request.actions().isEmpty()) {
            throw new IllegalArgumentException("At least one action is required");
        }
        for (ActionSpec action : request.actions()) {
            if (action == null) throw new IllegalArgumentException("Action cannot be null");
            requireText(action.getType(), "Action type");
            validateDeviceInHome(action.getDeviceId(), homeId, "Action");
            switch (action.getType()) {
                case "ON", "OFF" -> { }
                case "SETTING" -> {
                    requireText(action.getSettingKey(), "SETTING action settingKey");
                    requireFinite(action.getSettingValue(), "SETTING action settingValue");
                }
                default -> throw new IllegalArgumentException("Unknown action type: " + action.getType());
            }
        }
    }

    private void validateTrigger(String homeId, TriggerBody trigger) {
        switch (trigger.type()) {
            case SENSOR -> {
                validateDeviceInHome(trigger.deviceId(), homeId, "Trigger");
                requireText(trigger.metric(), "Trigger metric");
                requireFinite(trigger.threshold(), "Trigger threshold");
                requireOperator(trigger.operator(), "Trigger");
                if (devices.require(trigger.deviceId()).getKind() != DeviceKind.SENSOR) {
                    throw new IllegalArgumentException("Trigger device must be a sensor");
                }
            }
            case TIME -> parseTime(trigger.time());
            case DEVICE_EVENT -> {
                validateDeviceInHome(trigger.deviceId(), homeId, "Trigger");
                if (trigger.status() == null) throw new IllegalArgumentException("Trigger status is required");
            }
        }
    }

    private static LocalTime parseTime(String time) {
        try {
            return LocalTime.parse(time).truncatedTo(ChronoUnit.MINUTES);
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Trigger time must be HH:mm");
        }
    }

    private void validateDeviceInHome(String deviceId, String homeId, String field) {
        requireText(deviceId, field + " deviceId");
        var device = devices.require(deviceId);
        if (!homeId.equals(device.getHomeId())) {
            throw new IllegalArgumentException(field + " device must belong to the same home as the rule");
        }
    }

    private void requireOperator(String operator, String field) {
        requireText(operator, field + " operator");
        try {
            Operator.valueOf(operator);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid operator for " + field + ": " + operator);
        }
    }

    private void requireFinite(Double value, String field) {
        if (value == null || !Double.isFinite(value)) {
            throw new IllegalArgumentException(field + " must be a finite number");
        }
    }

    private void requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
    }

    private void apply(
            RuleEntity e,
            RuleRequest r) {

        e.setName(r.name());

        e.setEnabled(
                r.enabled() == null || r.enabled());

        e.setCooldownSeconds(
                r.cooldownSeconds() == null
                        ? 0
                        : r.cooldownSeconds());

        TriggerBody t = r.trigger();
        boolean sensor = t.type() == TriggerType.SENSOR;
        boolean timed = t.type() == TriggerType.TIME;
        e.setTriggerType(t.type());
        e.setTriggerDeviceId(timed ? null : t.deviceId());
        e.setTriggerMetric(sensor ? t.metric() : null);
        e.setTriggerOperator(sensor ? t.operator() : null);
        e.setTriggerThreshold(sensor ? t.threshold() : 0.0);
        e.setTriggerStatus(t.type() == TriggerType.DEVICE_EVENT ? t.status() : null);
        e.setTriggerTime(timed ? parseTime(t.time()).toString() : null);
        e.setTriggerDays(timed
                ? t.days().stream().sorted().map(DayOfWeek::name).collect(Collectors.joining(","))
                : null);

        e.setActions(new ArrayList<>(r.actions()));

        e.setConditions(
                r.conditions() == null
                        ? new ArrayList<>()
                        : new ArrayList<>(r.conditions()));
    }

    Rule toRule(RuleEntity e) {

        RuleBuilder b = new RuleBuilder(e.getName())
                .id(e.getId())
                .forHome(e.getHomeId())
                .when(toTrigger(e))
                .cooldown(Duration.ofSeconds(
                        e.getCooldownSeconds()))
                .enabled(e.isEnabled());

        e.getConditions().forEach(
                c -> b.addCondition(
                        toCondition(c, e.getHomeId())));

        e.getActions().forEach(
                a -> b.addAction(toAction(a)));

        return b.build();
    }

    private static Trigger toTrigger(RuleEntity e) {
        return switch (e.getTriggerType()) {
            case SENSOR -> new Trigger(e.getTriggerDeviceId(), e.getTriggerMetric(), e.getTriggerThreshold(),
                    Operator.valueOf(e.getTriggerOperator()));
            case TIME -> Trigger.atTime(LocalTime.parse(e.getTriggerTime()), daysOf(e));
            case DEVICE_EVENT -> Trigger.onStatus(e.getTriggerDeviceId(), e.getTriggerStatus());
        };
    }

    private static Set<DayOfWeek> daysOf(RuleEntity e) {
        if (e.getTriggerDays() == null || e.getTriggerDays().isEmpty()) return Set.of();
        return Arrays.stream(e.getTriggerDays().split(",")).map(DayOfWeek::valueOf).collect(Collectors.toSet());
    }

    private ICondition toCondition(
            ConditionSpec c,
            String homeId) {

        return switch (c.getType()) {

            case "STATE" -> new StateCondition(
                    devices,
                    c.getDeviceId(),
                    c.getMetric(),
                    Operator.valueOf(c.getOperator()),
                    c.getValue());

            case "HEALTHY" ->
                    new DeviceHealthyCondition(
                            devices,
                            c.getDeviceId());

            case "TIME_RANGE" -> new TimeRangeCondition(
                    LocalTime.parse(c.getFromTime()),
                    LocalTime.parse(c.getToTime()));

            case "RECENT_MOTION" -> {

                if (c.getWindowSeconds() == null ||
                        c.getWindowSeconds() <= 0) {

                    throw new IllegalArgumentException(
                            "Recent motion window must be positive");
                }

                if (c.getExpectRecent() == null) {
                    throw new IllegalArgumentException(
                            "ExpectRecent is required");
                }

                yield new RecentMotionCondition(
                        c.getDeviceId(),
                        Duration.ofSeconds(
                                c.getWindowSeconds()),
                        c.getExpectRecent());
            }

            case "TOTAL_POWER" -> {

                if (c.getOperator() == null ||
                        c.getValue() == null) {

                    throw new IllegalArgumentException(
                            "TOTAL_POWER requires operator and value");
                }

                yield new TotalPowerCondition(
                        devices,
                        homeId,
                        Operator.valueOf(c.getOperator()),
                        c.getValue());
            }

            default -> throw new IllegalArgumentException(
                    "Unknown condition type: " + c.getType());
        };
    }

    private RuleAction toAction(ActionSpec a) {

        return switch (a.getType()) {

            case "ON" -> new SwitchAction(
                    devices,
                    a.getDeviceId(),
                    true);

            case "OFF" -> new SwitchAction(
                    devices,
                    a.getDeviceId(),
                    false);

            case "SETTING" -> new SettingAction(
                    devices,
                    a.getDeviceId(),
                    a.getSettingKey(),
                    a.getSettingValue());

            default -> throw new IllegalArgumentException(
                    "Unknown action type: " + a.getType());
        };
    }

    private RuleResponse toResponse(RuleEntity e) {

        return new RuleResponse(
                e.getId(),
                e.getHomeId(),
                e.getName(),
                e.isEnabled(),
                e.getCooldownSeconds(),

                new TriggerBody(
                        e.getTriggerType(),
                        e.getTriggerDeviceId(),
                        e.getTriggerMetric(),
                        e.getTriggerOperator(),
                        e.getTriggerType() == TriggerType.SENSOR ? e.getTriggerThreshold() : null,
                        e.getTriggerStatus(),
                        e.getTriggerTime(),
                        daysOf(e)),

                e.getConditions(),
                e.getActions());
    }
}
