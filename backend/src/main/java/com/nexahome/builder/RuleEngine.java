package com.nexahome.builder;

import com.nexahome.dto.SensorReading;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.observer.SensorHub;
import com.nexahome.observer.SensorObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

@Service
public class RuleEngine implements SensorObserver {
    private static final Logger log = LoggerFactory.getLogger(RuleEngine.class);
    private final List<Rule> rules = new CopyOnWriteArrayList<>();
    private final Queue<StatusEvent> deviceEvents = new ConcurrentLinkedQueue<>();
    private volatile Consumer<RuleRun> runListener = run -> { };

    private record StatusEvent(String homeId, String deviceId, String deviceName, DeviceStatus status) {}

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

    /** Called after a rule has fired. */
    public void setRunListener(Consumer<RuleRun> listener) { this.runListener = Objects.requireNonNull(listener); }

    /** Runs the rules scheduled for this minute. */
    public void onTime(LocalDateTime now) {
        for (Rule rule : rules) {
            run(rule, rule.getTrigger().matchesTime(now), "scheduled for " + rule.getTrigger().getTime());
        }
    }

    // Only queued here: the device is still locked by whoever changed it
    public void deviceStatusChanged(String homeId, String deviceId, String deviceName, DeviceStatus status) {
        deviceEvents.add(new StatusEvent(homeId, deviceId, deviceName, status));
    }

    /** Runs the rules for the device changes since the last call. */
    public void processDeviceEvents() {
        for (int i = deviceEvents.size(); i > 0; i--) {
            StatusEvent event = deviceEvents.poll();
            if (event == null) return;
            for (Rule rule : rules) {
                boolean matches = rule.getHomeId().equals(event.homeId())
                        && rule.getTrigger().matchesStatus(event.deviceId(), event.status());
                run(rule, matches, event.deviceName() + " changed to " + event.status());
            }
        }
    }

    private void run(Rule rule, boolean triggered, String cause) {
        try {
            rule.tryRun(triggered, cause).ifPresent(runListener);
        } catch (RuntimeException ex) {
            log.error("Rule evaluation failed for {}", rule.getId(), ex);
        }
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
            run(rule, rule.getTrigger().match(reading),
                    String.format(Locale.ROOT, "%s = %.1f", reading.metric(), reading.value()));
        }
    }
}
