package com.nexahome.builder;

import com.nexahome.dto.SensorReading;
import com.nexahome.observer.SensorHub;
import com.nexahome.observer.SensorObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class RuleEngine implements SensorObserver {
    private static final Logger log = LoggerFactory.getLogger(RuleEngine.class);
    private final List<Rule> rules = new CopyOnWriteArrayList<>();

    public RuleEngine(SensorHub hub) { hub.attach(this); }

    public synchronized void addRule(Rule rule) {
        Objects.requireNonNull(rule, "Rule cannot be null");
        if (rule.getId() == null || rule.getId().isBlank()) throw new IllegalArgumentException("Rule ID is required");
        if (rules.stream().anyMatch(existing -> existing.getId().equals(rule.getId()))) {
            throw new IllegalArgumentException("Rule already exists: " + rule.getId());
        }
        rules.add(rule);
    }

    public synchronized void removeRule(String id) {
        if (id != null) rules.removeIf(rule -> Objects.equals(rule.getId(), id));
    }

    public synchronized void replaceRule(Rule rule) {
        Objects.requireNonNull(rule, "Rule cannot be null");
        removeRule(rule.getId());
        addRule(rule);
    }

    public List<Rule> getRules() { return List.copyOf(rules); }

    @Override
    public void onReading(SensorReading reading) {
        if (reading == null) return;
        for (Rule rule : getRules()) {
            if (!Objects.equals(rule.getHomeId(), reading.homeId())) continue;
            boolean updateFailed = false;
            for (ICondition condition : rule.getConditions()) {
                if (condition instanceof SensorObserver observer) {
                    try { observer.onReading(reading); }
                    catch (RuntimeException ex) {
                        updateFailed = true;
                        log.error("Sensor condition update failed for rule {}", rule.getId(), ex);
                    }
                }
            }
            if (updateFailed) continue;
            try { rule.tryFire(reading); }
            catch (RuntimeException ex) { log.error("Rule evaluation failed for {}", rule.getId(), ex); }
        }
    }
}
