package com.nexahome.energy;

import static com.nexahome.seed.SeedIds.HOME;
import static com.nexahome.seed.SeedIds.LIVING_AC;
import static com.nexahome.seed.SeedIds.USER_CLEANER;
import static com.nexahome.seed.SeedIds.USER_OMAR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.nexahome.dto.EnergyDtos.DailyKwhDto;
import com.nexahome.dto.EnergyDtos.PolicyEstimate;
import com.nexahome.dto.EnergyDtos.TopConsumersDto;
import com.nexahome.exception.ForbiddenException;
import com.nexahome.service.DeviceRegistry;
import com.nexahome.service.SceneService;

@SpringBootTest
class EnergyManagerTest {
    @Autowired EnergyManager energy;
    @Autowired SceneService scenes;
    @Autowired DeviceRegistry devices;
    @Autowired EnergyHistory history;

    @Test
    void switchingToEcoChangesTheSetpointAndUndoRestoresIt() {
        Object before = devices.require(LIVING_AC).getReadings().get("setpoint");

        energy.setPolicy(USER_OMAR, HOME, "eco");
        assertThat(energy.getPolicy(USER_OMAR, HOME).getName()).isEqualTo("ECO");
        assertThat(devices.require(LIVING_AC).getReadings().get("setpoint")).isEqualTo(26.0);

        scenes.undo(USER_OMAR, HOME);
        assertThat(devices.require(LIVING_AC).getReadings().get("setpoint")).isEqualTo(before);
    }

    @Test
    void undoPutsThePreviousPolicyBack() {
        energy.setPolicy(USER_OMAR, HOME, "COMFORT");
        energy.setPolicy(USER_OMAR, HOME, "ECO");

        scenes.undo(USER_OMAR, HOME);

        assertThat(energy.getPolicy(USER_OMAR, HOME).getName()).isEqualTo("COMFORT");
    }

    @Test
    void comparisonStillShowsSavingsAfterSwitchingToAway() {
        energy.setPolicy(USER_OMAR, HOME, "AWAY");

        List<PolicyEstimate> estimates = energy.compare(USER_OMAR, HOME);

        PolicyEstimate away = estimates.stream().filter(e -> e.policy().equals("AWAY")).findFirst().orElseThrow();
        assertThat(away.savedKwh()).isPositive();

        scenes.undo(USER_OMAR, HOME);
    }

    @Test
    void dailyTotalsCoverTheRequestedDaysAndIncludeToday() {
        history.record(HOME, LocalDate.now(), 1000, 3600);

        List<DailyKwhDto> week = history.lastDays(USER_OMAR, HOME, 7);

        assertThat(week).hasSize(7);
        assertThat(week.get(6).date()).isEqualTo(LocalDate.now());
        assertThat(week.get(6).kwh()).isGreaterThanOrEqualTo(1.0);
        assertThat(week.get(0).kwh()).isZero();
        assertThatThrownBy(() -> history.lastDays(USER_OMAR, HOME, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> history.lastDays(USER_CLEANER, HOME, 7)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void guestCannotSwitchPolicy() {
        assertThatThrownBy(() -> energy.setPolicy(USER_CLEANER, HOME, "AWAY"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void unknownPolicyIsRejected() {
        assertThatThrownBy(() -> energy.setPolicy(USER_OMAR, HOME, "TURBO"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void comparisonListsComfortFirstAndSavingsForTheOthers() {
        List<PolicyEstimate> estimates = energy.compare(USER_OMAR, HOME);

        assertThat(estimates).extracting(PolicyEstimate::policy).containsExactly("COMFORT", "ECO", "AWAY");
        assertThat(estimates.get(0).savedKwh()).isZero();
        assertThat(estimates.get(1).savedEgp()).isPositive();
        assertThat(estimates.get(2).savedKwh()).isGreaterThan(estimates.get(1).savedKwh());
    }

    @Test
    void topConsumersAreSortedFromHighestToLowest() {
        TopConsumersDto result = energy.topConsumers(USER_OMAR, HOME);

        assertThat(result.consumers()).hasSizeLessThanOrEqualTo(5);
        assertThat(result.consumers()).isSortedAccordingTo((a, b) -> Double.compare(b.watts(), a.watts()));
        assertThat(result.totalWatts()).isPositive();
    }
}
