package com.nexahome.builder;

import com.nexahome.dto.SensorReading;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class Rule {

    private final String id;
    private final String name;
    private final String homeId;
    private final Trigger trigger;
    private final List<RuleAction> actions;
    private final List<ICondition> conditions;
    private final Duration cooldown;
    private final boolean enabled;
    private volatile Instant lastFired = Instant.MIN;

    Rule(String name, String homeId, Trigger trigger, List<RuleAction> actions,
         List<ICondition> conditions, Duration cooldown, boolean enabled) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.homeId = homeId;
        this.trigger = trigger;
        this.actions = List.copyOf(actions);        // نسخة غير قابلة للتعديل
        this.conditions = List.copyOf(conditions);
        this.cooldown = cooldown;
        this.enabled = enabled;
    }

    public boolean shouldFire(SensorReading reading) {
        if (!enabled) return false;
        if (!trigger.match(reading)) return false;
        if (Duration.between(lastFired, Instant.now()).compareTo(cooldown) < 0) return false;
        return conditions.stream().allMatch(ICondition::isMet);
    }

    public void fire() {
        lastFired = Instant.now();
        for (RuleAction action : actions) {
            try {
                action.execute();
            } catch (RuntimeException e) {
                System.err.println("Rule '" + name + "': action failed: " + e.getMessage());
            }
        }
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getHomeId() { return homeId; }
    public Trigger getTrigger() { return trigger; }
    public List<RuleAction> getActions() { return actions; }
    public List<ICondition> getConditions() { return conditions; }
    public Duration getCooldown() { return cooldown; }
    public boolean isEnabled() { return enabled; }
}