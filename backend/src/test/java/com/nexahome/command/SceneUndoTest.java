package com.nexahome.command;

import static com.nexahome.seed.SeedIds.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nexahome.enums.DeviceStatus;
import com.nexahome.proxy.AccessDeniedException;
import com.nexahome.service.DeviceRegistry;
import com.nexahome.service.HomeService;
import com.nexahome.service.SceneService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SceneUndoTest {
    @Autowired SceneService scenes;
    @Autowired HomeService home;
    @Autowired DeviceRegistry devices;

    private DeviceStatus status(String id) { return devices.require(id).getStatus(); }

    @Test
    void undoRestoresOnlyWhatWasOn() {
        home.turnOn(USER_OMAR, KITCHEN_LIGHT);
        home.turnOff(USER_OMAR, BEDROOM_LAMP);

        scenes.goodNight(USER_OMAR, HOME);
        assertThat(status(KITCHEN_LIGHT)).isEqualTo(DeviceStatus.OFF);

        scenes.undo(USER_OMAR, HOME);
        assertThat(status(KITCHEN_LIGHT)).isEqualTo(DeviceStatus.ONLINE);
        assertThat(status(BEDROOM_LAMP)).isEqualTo(DeviceStatus.OFF);
    }

    @Test
    void undoRestoresBrightness() {
        home.updateSettings(USER_OMAR, LIVING_CEILING_LIGHT, Map.of("brightness", 80));
        home.updateSettings(USER_OMAR, LIVING_CEILING_LIGHT, Map.of("brightness", 30));
        scenes.undo(USER_OMAR, HOME);

        Object brightness = devices.require(LIVING_CEILING_LIGHT).getReadings().get("brightness");
        assertThat(((Number) brightness).intValue()).isEqualTo(80);
    }

    @Test
    void guestCannotRunGoodNight() {
        assertThatThrownBy(() -> scenes.goodNight(USER_CLEANER, HOME))
                .isInstanceOf(AccessDeniedException.class);
    }
}
