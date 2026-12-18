package com.nexahome.builder;

import com.nexahome.entity.Trigger;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class RuleBuilder {
    private final String name;
    private String id;
    private String homeId;
    private Trigger trigger;
    private final List<ICondition> conditions = new ArrayList<>();
    private final List<IAction> actions = new ArrayList<>();
    private Duration cooldown = Duration.ZERO;
    private boolean enabled = true;

    public RuleBuilder(String name) { this.name = name; }
    public RuleBuilder id(String id) { this.id = id; return this; }
    public RuleBuilder forHome(String homeId) { this.homeId = homeId; return this; }
    public RuleBuilder when(Trigger trigger) { this.trigger = trigger; return this; }

    public RuleBuilder addCondition(ICondition condition) {
        if (condition == null) throw new IllegalArgumentException("Condition cannot be null");
        conditions.add(condition);
        return this;
    }

    public RuleBuilder addAction(IAction action) {
        if (action == null) throw new IllegalArgumentException("Action cannot be null");
        actions.add(action);
        return this;
    }

    public RuleBuilder cooldown(Duration cooldown) {
        if (cooldown == null || cooldown.isNegative()) throw new IllegalArgumentException("Cooldown cannot be null or negative");
        this.cooldown = cooldown;
        return this;
    }

    public RuleBuilder enabled(boolean enabled) { this.enabled = enabled; return this; }

    public Rule build() {
        validate();
        return new Rule(id, name, homeId, trigger, actions, conditions, cooldown, enabled);
    }

    private void validate() {
        requireText(id, "Rule ID is required");
        requireText(name, "Rule name is required");
        requireText(homeId, "Home ID is required");
        if (trigger == null) throw new IllegalStateException("A trigger is required");
        if (actions.isEmpty()) throw new IllegalStateException("At least one action is required");
    }

    private static void requireText(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalStateException(message);
    }
}
