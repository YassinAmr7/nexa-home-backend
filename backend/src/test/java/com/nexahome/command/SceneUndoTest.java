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
    void areaOnTurnsOnTheRoomsLightsAndAcsAndUndoTurnsThemBackOff() {
        home.turnOff(USER_OMAR, LIVING_CEILING_LIGHT);
        home.turnOff(USER_OMAR, LIVING_FLOOR_LAMP);
        home.turnOff(USER_OMAR, LIVING_AC);
        home.turnOff(USER_OMAR, LIVING_TV_PLUG);

        scenes.areaOn(USER_OMAR, HOME, ROOM_LIVING);
        assertThat(status(LIVING_CEILING_LIGHT)).isEqualTo(DeviceStatus.ONLINE);
        assertThat(status(LIVING_FLOOR_LAMP)).isEqualTo(DeviceStatus.ONLINE);
        assertThat(status(LIVING_AC)).isEqualTo(DeviceStatus.ONLINE);
        assertThat(status(LIVING_TV_PLUG)).isEqualTo(DeviceStatus.OFF); // plugs aren't switched by areas

        scenes.undo(USER_OMAR, HOME);
        assertThat(status(LIVING_CEILING_LIGHT)).isEqualTo(DeviceStatus.OFF);
        assertThat(status(LIVING_FLOOR_LAMP)).isEqualTo(DeviceStatus.OFF);
        assertThat(status(LIVING_AC)).isEqualTo(DeviceStatus.OFF);

        // Back to the seed state for the other tests sharing this context.
        home.turnOn(USER_OMAR, LIVING_CEILING_LIGHT);
        home.turnOn(USER_OMAR, LIVING_AC);
        home.turnOn(USER_OMAR, LIVING_TV_PLUG);
    }

    @Test
    void areaOnSkipsFaultyDevicesInsteadOfFailing() {
        home.turnOff(USER_OMAR, BEDROOM_LAMP);
        home.reportFault(USER_OMAR, BEDROOM_AC, "compressor stuck");

        scenes.areaOn(USER_OMAR, HOME, FLOOR_2);
        assertThat(status(BEDROOM_LAMP)).isEqualTo(DeviceStatus.ONLINE);
        assertThat(status(BEDROOM_AC)).isEqualTo(DeviceStatus.FAULT);
    }

    @Test
    void guestCannotTurnOnARoomOutsideTheirAccess() {
        home.turnOff(USER_OMAR, BEDROOM_LAMP);
        assertThatThrownBy(() -> scenes.areaOn(USER_CLEANER, HOME, ROOM_BEDROOM))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void guestCannotRunGoodNight() {
        assertThatThrownBy(() -> scenes.goodNight(USER_CLEANER, HOME))
                .isInstanceOf(AccessDeniedException.class);
    }
}
