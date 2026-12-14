package com.nexahome.builder;

import com.nexahome.dto.SensorReading;
import com.nexahome.entity.Trigger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class Rule {
    private static final Logger log = LoggerFactory.getLogger(Rule.class);
    private final String id;
    private final String name;
    private final String homeId;
    private final Trigger trigger;
    private final List<RuleAction> actions;
    private final List<ICondition> conditions;
    private final Duration cooldown;
    private final boolean enabled;
    private Instant lastFired = Instant.MIN;

    Rule(String id, String name, String homeId, Trigger trigger, List<RuleAction> actions,
         List<ICondition> conditions, Duration cooldown, boolean enabled) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.homeId = Objects.requireNonNull(homeId);
        this.trigger = Objects.requireNonNull(trigger);
        this.actions = List.copyOf(actions);
        this.conditions = List.copyOf(conditions);
        this.cooldown = Objects.requireNonNull(cooldown);
        this.enabled = enabled;
    }

    public boolean shouldFire(SensorReading reading) {
        synchronized (this) {
            return canFire(trigger.match(reading), Instant.now());
        }
    }

    /** Atomically checks the trigger/conditions/cooldown and executes at most once per cooldown window. */
    public boolean tryFire(SensorReading reading) {
        return tryRun(trigger.match(reading), "sensor reading").isPresent();
    }

    /** Runs the actions if the trigger matched and the rule is allowed to fire now. */
    public synchronized Optional<RuleRun> tryRun(boolean triggered, String cause) {
        Instant now = Instant.now();
        if (!canFire(triggered, now)) return Optional.empty();
        lastFired = now;
        List<String> done = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        for (RuleAction action : actions) {
            try {
                action.execute();
                done.add(action.describe());
            } catch (RuntimeException ex) {
                log.warn("Action failed for rule '{}' ({}): {}", name, id, ex.getMessage());
                failed.add(action.describe() + " (" + ex.getMessage() + ")");
            }
        }
        return Optional.of(new RuleRun(id, name, homeId, cause, List.copyOf(done), List.copyOf(failed), now));
    }

    private boolean canFire(boolean triggered, Instant now) {
        if (!enabled || !triggered) return false;
        if (!lastFired.equals(Instant.MIN) && Duration.between(lastFired, now).compareTo(cooldown) < 0) return false;
        return conditions.stream().allMatch(ICondition::isMet);
    }

    /** Kept for callers that explicitly need to execute actions; engine should use tryFire(). */
    public synchronized void fire() {
        lastFired = Instant.now();
        for (RuleAction action : actions) {
            try { action.execute(); }
            catch (RuntimeException ex) { log.error("Action failed for rule '{}' ({})", name, id, ex); }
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
