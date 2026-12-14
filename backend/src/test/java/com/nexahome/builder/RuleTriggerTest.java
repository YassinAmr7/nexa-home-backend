package com.nexahome.builder;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.nexahome.entity.Trigger;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.observer.SensorHub;

class RuleTriggerTest {
    private static final LocalDateTime MONDAY_1710 = LocalDateTime.of(2026, 12, 14, 17, 10);

    private final RuleEngine engine = new RuleEngine(new SensorHub());
    private final List<RuleRun> runs = new ArrayList<>();

    @BeforeEach
    void listen() {
        engine.setRunListener(runs::add);
    }

    @Test
    void scheduledRuleRunsAtItsTimeOnItsDaysOnly() {
        engine.addRule(rule("weekday", Trigger.atTime(LocalTime.of(17, 10), Set.of(DayOfWeek.MONDAY))).build());

        engine.onTime(MONDAY_1710.minusMinutes(1));
        engine.onTime(MONDAY_1710.plusDays(1));
        assertThat(runs).isEmpty();

        engine.onTime(MONDAY_1710);
        engine.onTime(MONDAY_1710.plusWeeks(1));
        assertThat(runs).hasSize(2);
        assertThat(runs.get(0).cause()).isEqualTo("scheduled for 17:10");
    }

    @Test
    void scheduleWithoutDaysRunsEveryDay() {
        engine.addRule(rule("daily", Trigger.atTime(LocalTime.of(17, 10), Set.of())).build());
        for (int day = 0; day < 7; day++) {
            engine.onTime(MONDAY_1710.plusDays(day));
        }
        assertThat(runs).hasSize(7);
    }

    @Test
    void deviceEventRuleRunsWhenThatDeviceEntersThatStatus() {
        engine.addRule(rule("fault", Trigger.onStatus("ac", DeviceStatus.FAULT)).build());

        engine.deviceStatusChanged("home-1", "ac", "AC", DeviceStatus.OFF);
        engine.deviceStatusChanged("home-1", "lamp", "Lamp", DeviceStatus.FAULT);
        engine.deviceStatusChanged("home-2", "ac", "AC", DeviceStatus.FAULT);
        engine.processDeviceEvents();
        assertThat(runs).isEmpty();

        engine.deviceStatusChanged("home-1", "ac", "AC", DeviceStatus.FAULT);
        engine.processDeviceEvents();
        engine.processDeviceEvents();
        assertThat(runs).hasSize(1);
        assertThat(runs.get(0).cause()).isEqualTo("AC changed to FAULT");
    }

    @Test
    void disabledRuleNeverRunsAndAFailedActionDoesNotStopTheOthers() {
        Trigger daily = Trigger.atTime(LocalTime.of(17, 10), Set.of());
        engine.addRule(rule("off", daily).enabled(false).build());
        engine.addRule(rule("half", daily).addAction(() -> {
            throw new IllegalStateException("unreachable");
        }).addAction(() -> { }).build());

        engine.onTime(MONDAY_1710);

        assertThat(runs).hasSize(1);
        assertThat(runs.get(0).ruleId()).isEqualTo("half");
        assertThat(runs.get(0).done()).hasSize(2);
        assertThat(runs.get(0).failed()).containsExactly("run action (unreachable)");
    }

    private static RuleBuilder rule(String id, Trigger trigger) {
        return new RuleBuilder(id).id(id).forHome("home-1").when(trigger).addAction(() -> { });
    }
}
