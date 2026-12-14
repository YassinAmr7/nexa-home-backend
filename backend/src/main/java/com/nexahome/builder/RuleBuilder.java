package com.nexahome.builder;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class RuleBuilder {
    private final String name;
    private String homeId;
    private Trigger trigger;
    private final List<ICondition> conditions = new ArrayList<>();
    private final List<RuleAction> actions = new ArrayList<>();
    private Duration cooldown = Duration.ZERO;   // اختياري
    private boolean enabled = true;              // اختياري

    public RuleBuilder(String name) {
        this.name = name;
    }

    public RuleBuilder forHome(String homeId)        { this.homeId = homeId; return this; }
    public RuleBuilder when(Trigger trigger)         { this.trigger = trigger; return this; }
    public RuleBuilder addCondition(ICondition c)     { conditions.add(c); return this; }
    public RuleBuilder addAction(RuleAction a)       { actions.add(a); return this; }
    public RuleBuilder cooldown(Duration cooldown)   { this.cooldown = cooldown; return this; }
    public RuleBuilder enabled(boolean enabled)      { this.enabled = enabled; return this; }

    public Rule build() {
        if (name == null || name.isBlank()) throw new IllegalStateException("Rule name is required");
        if (homeId == null)                 throw new IllegalStateException("homeId is required");
        if (trigger == null)                throw new IllegalStateException("A trigger is required");
        if (actions.isEmpty())              throw new IllegalStateException("At least one action is required");
        return new Rule(name, homeId, trigger, actions, conditions, cooldown, enabled);
    }
}