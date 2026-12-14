package com.nexahome.chain;

import static com.nexahome.seed.SeedIds.BEDROOM_AC;
import static com.nexahome.seed.SeedIds.HOME;
import static com.nexahome.seed.SeedIds.USER_CLEANER;
import static com.nexahome.seed.SeedIds.USER_MONA;
import static com.nexahome.seed.SeedIds.USER_OMAR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.nexahome.dto.AlertDtos.AlertDto;
import com.nexahome.dto.NotificationDtos.NotificationDto;
import com.nexahome.enums.AlertSeverity;
import com.nexahome.exception.ForbiddenException;
import com.nexahome.exception.NotFoundException;
import com.nexahome.service.AlertService;
import com.nexahome.service.DeviceRegistry;
import com.nexahome.service.NotificationService;

@SpringBootTest
class AlertChainTest {
    @Autowired AlertService alerts;
    @Autowired DeviceRegistry devices;
    @Autowired NotificationService notifications;

    // the seeded bedroom AC starts in a fault, so every test starts from a healthy one
    @BeforeEach
    void repairBedroomAc() {
        devices.require(BEDROOM_AC).reconnect();
    }

    @Test
    void faultRaisesACriticalAlertForTheOwners() {
        devices.require(BEDROOM_AC).reportFault("compressor stuck");

        AlertDto latest = alerts.list(USER_OMAR, HOME, false).get(0);

        assertThat(latest.severity()).isEqualTo(AlertSeverity.CRITICAL);
        assertThat(latest.escalated()).isFalse();
        assertThat(latest.deviceId()).isEqualTo(BEDROOM_AC);
        assertThat(latest.message()).contains("compressor stuck");
        assertThat(notifications.list(USER_OMAR, false)).extracting(NotificationDto::alertId).contains(latest.id());
        assertThat(notifications.list(USER_MONA, false)).extracting(NotificationDto::alertId)
                .doesNotContain(latest.id());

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

    @Test
    void unacknowledgedCriticalAlertGoesToEveryMemberAfterTheDelay() {
        alerts.raise(HOME, null, AlertSeverity.CRITICAL, "nobody answers");
        AlertDto alert = findOpen("nobody answers");

        alerts.escalateOverdue(Instant.now().plusSeconds(31));

        assertThat(findOpen("nobody answers").escalated()).isTrue();
        for (String user : List.of(USER_OMAR, USER_MONA, USER_CLEANER)) {
            assertThat(notifications.list(user, false)).extracting(NotificationDto::alertId).contains(alert.id());
        }
    }

    @Test
    void criticalAlertIsNotEscalatedBeforeTheDelay() {
        alerts.raise(HOME, null, AlertSeverity.CRITICAL, "just raised");

        alerts.escalateOverdue(Instant.now());

        assertThat(findOpen("just raised").escalated()).isFalse();
    }

    @Test
    void acknowledgedCriticalAlertIsNotEscalated() {
        alerts.raise(HOME, null, AlertSeverity.CRITICAL, "someone saw it");
        alerts.acknowledge(USER_OMAR, HOME, findOpen("someone saw it").id());

        alerts.escalateOverdue(Instant.now().plusSeconds(31));

        AlertDto stored = alerts.list(USER_OMAR, HOME, false).stream()
                .filter(a -> a.message().equals("someone saw it")).findFirst().orElseThrow();
        assertThat(stored.escalated()).isFalse();
    }

    @Test
    void resolvingAnAlertClosesIt() {
        alerts.raise(HOME, null, AlertSeverity.WARNING, "to resolve");
        AlertDto alert = findOpen("to resolve");

        AlertDto done = alerts.resolve(USER_MONA, HOME, alert.id());

        assertThat(done.resolved()).isTrue();
        assertThat(done.resolvedBy()).isEqualTo(USER_MONA);
        assertThat(alerts.list(USER_OMAR, HOME, true)).extracting(AlertDto::id).doesNotContain(alert.id());
    }

    @Test
    void guestCannotResolve() {
        alerts.raise(HOME, null, AlertSeverity.WARNING, "guest resolve");
        String id = findOpen("guest resolve").id();

        assertThatThrownBy(() -> alerts.resolve(USER_CLEANER, HOME, id)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void reconnectingResolvesTheDeviceAlerts() {
        devices.require(BEDROOM_AC).reportFault("overheated");
        AlertDto fault = alerts.list(USER_OMAR, HOME, true).stream()
                .filter(a -> a.message().contains("overheated")).findFirst().orElseThrow();

        devices.require(BEDROOM_AC).reconnect();

        AlertDto stored = alerts.list(USER_OMAR, HOME, false).stream()
                .filter(a -> a.id().equals(fault.id())).findFirst().orElseThrow();
        assertThat(stored.resolved()).isTrue();
    }

    @Test
    void notificationCanBeMarkedAsRead() {
        alerts.raise(HOME, null, AlertSeverity.CRITICAL, "read me");
        AlertDto alert = findOpen("read me");
        NotificationDto notification = notifications.list(USER_OMAR, true).stream()
                .filter(n -> n.alertId().equals(alert.id())).findFirst().orElseThrow();

        notifications.markRead(USER_OMAR, notification.id());

        assertThat(notifications.list(USER_OMAR, true)).extracting(NotificationDto::id)
                .doesNotContain(notification.id());
    }

    @Test
    void userCannotReadSomeoneElsesNotification() {
        alerts.raise(HOME, null, AlertSeverity.CRITICAL, "private");
        AlertDto alert = findOpen("private");
        String id = notifications.list(USER_OMAR, false).stream()
                .filter(n -> n.alertId().equals(alert.id())).findFirst().orElseThrow().id();

        assertThatThrownBy(() -> notifications.markRead(USER_MONA, id)).isInstanceOf(NotFoundException.class);
    }

    private AlertDto findOpen(String message) {
        return alerts.list(USER_OMAR, HOME, true).stream()
                .filter(a -> a.message().equals(message)).findFirst().orElseThrow();
    }
}
