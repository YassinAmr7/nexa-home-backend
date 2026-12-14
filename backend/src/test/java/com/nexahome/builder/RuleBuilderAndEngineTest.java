package com.nexahome.builder;

import com.nexahome.dto.SensorReading;
import com.nexahome.enums.Operator;
import com.nexahome.entity.Trigger;
import com.nexahome.observer.SensorHub;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RuleBuilderAndEngineTest {
    private SensorReading reading(String device, String metric, double value) {
        return new SensorReading("home-1", device, "room-1", metric, value, "unit", Instant.now());
    }

    @Test
    void builderRequiresIdentityHomeTriggerAndAction() {
        assertThrows(IllegalStateException.class, () -> new RuleBuilder("Rule").build());
        assertThrows(IllegalStateException.class, () -> new RuleBuilder("Rule").id("r1").forHome("h1").build());
        assertThrows(IllegalStateException.class, () -> new RuleBuilder("Rule").id("r1").forHome("h1")
                .when(new Trigger("d1", "temperature", 20, Operator.GREATER_THAN)).build());
    }

    @Test
    void builderRejectsNegativeCooldownAndNullActionsOrConditions() {
        RuleBuilder builder = new RuleBuilder("Rule").id("r1").forHome("h1")
                .when(new Trigger("d1", "temperature", 20, Operator.GREATER_THAN));
        assertThrows(IllegalArgumentException.class, () -> builder.cooldown(Duration.ofSeconds(-1)));
        assertThrows(IllegalArgumentException.class, () -> builder.addAction(null));
        assertThrows(IllegalArgumentException.class, () -> builder.addCondition(null));
    }

    @Test
    void engineFiresOnlyForMatchingHomeDeviceMetricAndThreshold() {
        SensorHub hub = new SensorHub();
        RuleEngine engine = new RuleEngine(hub);
        AtomicInteger calls = new AtomicInteger();
        Rule rule = new RuleBuilder("Hot room").id("r1").forHome("home-1")
                .when(new Trigger("sensor-1", "temperature", 25, Operator.GREATER_THAN))
                .addAction(calls::incrementAndGet).build();
        engine.addRule(rule);

        hub.notifyObservers(reading("sensor-2", "temperature", 30));
        hub.notifyObservers(new SensorReading("other-home", "sensor-1", "room-1", "temperature", 30, "C", Instant.now()));
        hub.notifyObservers(reading("sensor-1", "humidity", 80));
        hub.notifyObservers(reading("sensor-1", "temperature", 24));
        assertEquals(0, calls.get());

        hub.notifyObservers(reading("sensor-1", "temperature", 26));
        assertEquals(1, calls.get());
    }

    @Test
    void engineAppliesCooldownAndDoesNotFireTwiceConcurrently() throws Exception {
        SensorHub hub = new SensorHub();
        RuleEngine engine = new RuleEngine(hub);
        AtomicInteger calls = new AtomicInteger();
        engine.addRule(new RuleBuilder("One shot").id("r1").forHome("home-1")
                .when(new Trigger("s1", "motion", 0, Operator.GREATER_THAN))
                .cooldown(Duration.ofMinutes(1)).addAction(calls::incrementAndGet).build());

        Runnable event = () -> hub.notifyObservers(reading("s1", "motion", 1));
        Thread first = new Thread(event);
        Thread second = new Thread(event);
        first.start(); second.start(); first.join(); second.join();
        assertEquals(1, calls.get());
    }

    @Test
    void sensorBasedConditionIsUpdatedBeforeRuleEvaluation() {
        SensorHub hub = new SensorHub();
        RuleEngine engine = new RuleEngine(hub);
        AtomicInteger calls = new AtomicInteger();
        RecentMotionCondition motion = new RecentMotionCondition("motion-1", Duration.ofMinutes(2), true);
        engine.addRule(new RuleBuilder("Motion then hot").id("r1").forHome("home-1")
                .when(new Trigger("temp-1", "temperature", 25, Operator.GREATER_THAN))
                .addCondition(motion).addAction(calls::incrementAndGet).build());

        hub.notifyObservers(reading("motion-1", "motion", 1));
        hub.notifyObservers(reading("temp-1", "temperature", 26));
        assertEquals(1, calls.get());
    }

    @Test
    void triggerHandlesNullAndRequiresExactDeviceAndMetric() {
        Trigger trigger = new Trigger("d1", "temperature", 20, Operator.GREATER_THAN);
        assertFalse(trigger.match(null));
        assertFalse(trigger.match(reading("d2", "temperature", 21)));
        assertFalse(trigger.match(reading("d1", "humidity", 21)));
        assertTrue(trigger.match(reading("d1", "temperature", 21)));
    }
}
