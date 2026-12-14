package com.nexahome.service;

import static com.nexahome.seed.SeedIds.BEDROOM_AC;
import static com.nexahome.seed.SeedIds.USER_CLEANER;
import static com.nexahome.seed.SeedIds.USER_MONA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.nexahome.enums.DeviceStatus;
import com.nexahome.exception.ForbiddenException;

@SpringBootTest
class DeviceFaultTest {
    @Autowired HomeService home;

    @Test
    void memberCanForceAFaultAndReconnect() {
        assertThat(home.reportFault(USER_MONA, BEDROOM_AC, "demo fault").status()).isEqualTo(DeviceStatus.FAULT);
        assertThat(home.reconnect(USER_MONA, BEDROOM_AC).status()).isNotEqualTo(DeviceStatus.FAULT);
    }

    @Test
    void memberCanTakeADeviceOfflineAndBringItBack() {
        assertThat(home.goOffline(USER_MONA, BEDROOM_AC).status()).isEqualTo(DeviceStatus.OFFLINE);
        assertThat(home.reconnect(USER_MONA, BEDROOM_AC).status()).isNotEqualTo(DeviceStatus.OFFLINE);
    }

    @Test
    void guestCannotForceAFault() {
        assertThatThrownBy(() -> home.reportFault(USER_CLEANER, BEDROOM_AC, "nope"))
                .isInstanceOf(ForbiddenException.class);
    }
}
