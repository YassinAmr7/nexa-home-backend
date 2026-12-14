package com.nexahome.builder;

import com.nexahome.dto.SensorReading;
import com.nexahome.observer.SensorHub;
import com.nexahome.observer.SensorObserver;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class RuleEngine implements SensorObserver {
    private final List<Rule> rules = new CopyOnWriteArrayList<>();

    public RuleEngine(SensorHub hub) {
        hub.attach(this);                      // بيسجل نفسه كمراقب
    }

    public void addRule(Rule rule)    { rules.add(rule); }
    public void removeRule(String id) { rules.removeIf(r -> r.getId().equals(id)); }
    public List<Rule> getRules()      { return List.copyOf(rules); }

    @Override
    public void onReading(SensorReading reading) {   // ⚠️ اسم الـ method
        for (Rule rule : rules) {
            if (rule.shouldFire(reading)) {
                rule.fire();
            }
        }
    }
}