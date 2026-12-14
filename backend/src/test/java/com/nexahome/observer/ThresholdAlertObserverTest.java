package com.nexahome.observer;

import static com.nexahome.seed.SeedIds.BEDROOM_SENSOR;
import static com.nexahome.seed.SeedIds.HOME;
import static com.nexahome.seed.SeedIds.LIVING_AC;
import static com.nexahome.seed.SeedIds.USER_OMAR;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.nexahome.dto.AlertDtos.AlertDto;
import com.nexahome.dto.SensorReading;
import com.nexahome.service.AlertService;

@SpringBootTest
class ThresholdAlertObserverTest {
    @Autowired SensorHub hub;
    @Autowired AlertService alerts;

    @Test
    void highPowerRaisesOneAlertUntilItGoesBackDown() {
        hub.notifyObservers(reading(LIVING_AC, "powerW", 1900));
        hub.notifyObservers(reading(LIVING_AC, "powerW", 2000));

        assertThat(countMatching("is using")).isEqualTo(1);

        hub.notifyObservers(reading(LIVING_AC, "powerW", 300));
        hub.notifyObservers(reading(LIVING_AC, "powerW", 1800));

        assertThat(countMatching("is using")).isEqualTo(2);
    }

    @Test
    void lowBatteryRaisesAnAlert() {
        hub.notifyObservers(reading(BEDROOM_SENSOR, "battery", 8));

        assertThat(countMatching("battery is low")).isEqualTo(1);
    }

    @Test
    void normalReadingsRaiseNothing() {
        int before = alerts.list(USER_OMAR, HOME, false).size();

        hub.notifyObservers(reading(LIVING_AC, "powerW", 400));
        hub.notifyObservers(reading(BEDROOM_SENSOR, "battery", 90));
        hub.notifyObservers(reading(LIVING_AC, "temperature", 80));

        assertThat(alerts.list(USER_OMAR, HOME, false)).hasSize(before);
    }

    private long countMatching(String text) {
        return alerts.list(USER_OMAR, HOME, false).stream().map(AlertDto::message)
                .filter(m -> m.contains(text)).count();
    }

    private SensorReading reading(String deviceId, String metric, double value) {
        return new SensorReading(HOME, deviceId, null, metric, value, "", Instant.now());
    }
}
