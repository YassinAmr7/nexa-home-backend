package com.nexahome.chain;

import static com.nexahome.seed.SeedIds.BEDROOM_AC;
import static com.nexahome.seed.SeedIds.HOME;
import static com.nexahome.seed.SeedIds.USER_CLEANER;
import static com.nexahome.seed.SeedIds.USER_OMAR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.nexahome.dto.AlertDtos.AlertDto;
import com.nexahome.enums.AlertSeverity;
import com.nexahome.exception.ForbiddenException;
import com.nexahome.service.AlertService;
import com.nexahome.service.DeviceRegistry;

@SpringBootTest
class AlertChainTest {
    @Autowired AlertService alerts;
    @Autowired DeviceRegistry devices;

    @Test
    void faultRaisesACriticalAlertThatIsEscalated() {
        devices.require(BEDROOM_AC).reportFault("compressor stuck");

        AlertDto latest = alerts.list(USER_OMAR, HOME, false).get(0);

        assertThat(latest.severity()).isEqualTo(AlertSeverity.CRITICAL);
        assertThat(latest.escalated()).isTrue();
        assertThat(latest.deviceId()).isEqualTo(BEDROOM_AC);
        assertThat(latest.message()).contains("compressor stuck");

        devices.require(BEDROOM_AC).reconnect();
    }

    @Test
    void goingOfflineRaisesAWarningThatIsNotEscalated() {
        devices.require(BEDROOM_AC).goOffline();

        AlertDto latest = alerts.list(USER_OMAR, HOME, false).get(0);

        assertThat(latest.severity()).isEqualTo(AlertSeverity.WARNING);
        assertThat(latest.escalated()).isFalse();

        devices.require(BEDROOM_AC).reconnect();
    }

    @Test
    void recoveryRaisesAnInfoAlert() {
        devices.require(BEDROOM_AC).reportFault("sensor error");
        devices.require(BEDROOM_AC).reconnect();

        AlertDto latest = alerts.list(USER_OMAR, HOME, false).get(0);

        assertThat(latest.severity()).isEqualTo(AlertSeverity.INFO);
    }

    @Test
    void everySeverityIsStoredByTheChain() {
        alerts.raise(HOME, null, AlertSeverity.INFO, "info");
        alerts.raise(HOME, null, AlertSeverity.WARNING, "warning");
        alerts.raise(HOME, null, AlertSeverity.CRITICAL, "critical");

        List<AlertDto> stored = alerts.list(USER_OMAR, HOME, false);

        assertThat(stored).extracting(AlertDto::message).contains("info", "warning", "critical");
    }

    @Test
    void acknowledgedAlertsLeaveTheOpenList() {
        alerts.raise(HOME, null, AlertSeverity.WARNING, "to acknowledge");
        AlertDto alert = alerts.list(USER_OMAR, HOME, true).stream()
                .filter(a -> a.message().equals("to acknowledge")).findFirst().orElseThrow();

        AlertDto done = alerts.acknowledge(USER_OMAR, HOME, alert.id());

        assertThat(done.acknowledged()).isTrue();
        assertThat(done.acknowledgedBy()).isEqualTo(USER_OMAR);
        assertThat(alerts.list(USER_OMAR, HOME, true)).extracting(AlertDto::id).doesNotContain(alert.id());
    }

    @Test
    void guestCannotAcknowledge() {
        alerts.raise(HOME, null, AlertSeverity.WARNING, "guest test");
        String id = alerts.list(USER_OMAR, HOME, true).get(0).id();

        assertThatThrownBy(() -> alerts.acknowledge(USER_CLEANER, HOME, id))
                .isInstanceOf(ForbiddenException.class);
    }
}
