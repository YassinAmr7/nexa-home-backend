package com.nexahome.composite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.composite.HomeComponent.Type;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.factory.LumaXFactory;
import com.nexahome.factory.VoltHomeFactory;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Composite pattern: a device and a whole tree are used through the same interface. */
class CompositeTest {
    private final LumaXFactory lumax = new LumaXFactory();
    private final VoltHomeFactory voltHome = new VoltHomeFactory();

    private ManagedDevice light(String id, boolean on) {
        ManagedDevice d = lumax.createLight(new DeviceSpec(id, "home", id, "room", Map.of("ratedWatts", "10")));
        if (on) d.turnOn();
        return d;
    }

    private ManagedDevice plug(String id, boolean on) {
        ManagedDevice d = voltHome.createPlug(new DeviceSpec(id, "home", id, "room", Map.of("loadWatts", "100")));
        if (on) d.turnOn();
        return d;
    }

    /** home > floor > (room > [light, group > [plug]]) */
    private ComponentGroup tree(ManagedDevice light, ManagedDevice plug) {
        ComponentGroup home = new ComponentGroup("home", Type.HOME, "Home");
        ComponentGroup floor = new ComponentGroup("floor", Type.FLOOR, "Floor 1");
        ComponentGroup room = new ComponentGroup("room", Type.ROOM, "Living");
        ComponentGroup group = new ComponentGroup("group", Type.GROUP, "Media");
        home.add(floor);
        floor.add(room);
        room.add(new DeviceLeaf(light));
        room.add(group);
        group.add(new DeviceLeaf(plug));
        return home;
    }

    @Test
    void powerIsSummedThroughEveryLevel() {
        ManagedDevice l = light("l1", true);
        ManagedDevice p = plug("p1", true);
        ComponentGroup home = tree(l, p);

        double expected = l.getCurrentPowerWatts() + p.getCurrentPowerWatts();
        assertThat(home.powerWatts()).isCloseTo(expected, within(0.001));
        assertThat(home.powerWatts()).isGreaterThan(100.0);
    }

    @Test
    void devicesAreCollectedFromTheWholeSubtree() {
        ComponentGroup home = tree(light("l1", true), plug("p1", true));

        assertThat(home.devices()).extracting(ManagedDevice::getId).containsExactlyInAnyOrder("l1", "p1");
        assertThat(home.deviceCount()).isEqualTo(2);
        assertThat(home.children()).hasSize(1);
    }

    @Test
    void turnOffAtTheTopReachesEveryDevice() {
        ManagedDevice l = light("l1", true);
        ManagedDevice p = plug("p1", true);

        tree(l, p).turnOff();

        assertThat(l.getStatus()).isEqualTo(DeviceStatus.OFF);
        assertThat(p.getStatus()).isEqualTo(DeviceStatus.OFF);
    }

    @Test
    void turnOnSkipsFaultyAndOfflineDevices() {
        ManagedDevice l = light("l1", false);
        ManagedDevice p = plug("p1", false);
        p.reportFault("broken");
        ManagedDevice gone = light("l2", false);
        gone.goOffline();
        ComponentGroup room = new ComponentGroup("room", Type.ROOM, "Room");
        room.add(new DeviceLeaf(l));
        room.add(new DeviceLeaf(p));
        room.add(new DeviceLeaf(gone));

        room.turnOn(); // must not throw

        assertThat(l.getStatus()).isEqualTo(DeviceStatus.ONLINE);
        assertThat(p.getStatus()).isEqualTo(DeviceStatus.FAULT);
        assertThat(gone.getStatus()).isEqualTo(DeviceStatus.OFFLINE);
    }

    @Test
    void turnOffSkipsOfflineDevices() {
        ManagedDevice l = light("l1", true);
        ManagedDevice gone = light("l2", true);
        gone.goOffline();
        ComponentGroup room = new ComponentGroup("room", Type.ROOM, "Room");
        room.add(new DeviceLeaf(l));
        room.add(new DeviceLeaf(gone));

        room.turnOff(); // must not throw

        assertThat(l.getStatus()).isEqualTo(DeviceStatus.OFF);
        assertThat(gone.getStatus()).isEqualTo(DeviceStatus.OFFLINE);
    }

    @Test
    void leafAndGroupShareTheSameInterface() {
        ManagedDevice l = light("l1", true);
        HomeComponent leaf = new DeviceLeaf(l);
        HomeComponent group = tree(l, plug("p1", true));

        for (HomeComponent c : new HomeComponent[] {leaf, group}) {
            assertThat(c.name()).isNotBlank();
            assertThat(c.powerWatts()).isGreaterThan(0.0);
            assertThat(c.devices()).isNotEmpty();
        }
        assertThat(leaf.type()).isEqualTo(Type.DEVICE);
        assertThat(leaf.children()).isEmpty();
    }

    @Test
    void emptyGroupHasNoPowerAndNoDevices() {
        ComponentGroup empty = new ComponentGroup("g", Type.GROUP, "Empty");
        assertThat(empty.powerWatts()).isZero();
        assertThat(empty.devices()).isEmpty();
    }
}
