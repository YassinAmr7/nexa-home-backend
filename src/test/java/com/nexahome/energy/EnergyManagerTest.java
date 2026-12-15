package com.nexahome.energy;

import static com.nexahome.seed.SeedIds.HOME;
import static com.nexahome.seed.SeedIds.LIVING_AC;
import static com.nexahome.seed.SeedIds.USER_CLEANER;
import static com.nexahome.seed.SeedIds.USER_OMAR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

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
