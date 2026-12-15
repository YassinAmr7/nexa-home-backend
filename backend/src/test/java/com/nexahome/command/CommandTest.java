package com.nexahome.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.exception.DeviceUnavailableException;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.factory.LumaXFactory;
import com.nexahome.proxy.DeviceController;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Command pattern without Spring: commands, the macro (scene) and the invoker with undo/redo. */
class CommandTest {
    private final LumaXFactory lumax = new LumaXFactory();

    /** A controller with no permission check, so the tests are only about commands. */
    private final DeviceController open = new DeviceController() {
        @Override public void execute(String userId, DeviceCommand command, String deviceId) { command.execute(); }
        @Override public void executeAll(String userId, DeviceCommand command, Collection<String> ids) {
            command.execute();
        }
    };

    private ManagedDevice light(String id, boolean on) {
        ManagedDevice d = lumax.createLight(new DeviceSpec(id, "home", id, "room", Map.of("ratedWatts", "10")));
        if (on) d.turnOn();
        return d;
    }

    @Test
    void turnOnThenUndoRestoresOff() {
        ManagedDevice l = light("l", false);
        TurnOnCommand cmd = new TurnOnCommand(l);

        cmd.execute();
        assertThat(l.getStatus()).isEqualTo(DeviceStatus.ONLINE);
        cmd.undo();
        assertThat(l.getStatus()).isEqualTo(DeviceStatus.OFF);
    }

    @Test
    void undoOfTurnOnDoesNothingWhenTheDeviceWasAlreadyOn() {
        ManagedDevice l = light("l", true);
        TurnOnCommand cmd = new TurnOnCommand(l);

        cmd.execute();
        cmd.undo();

        assertThat(l.getStatus()).isEqualTo(DeviceStatus.ONLINE); // it was on before, so it stays on
    }

    @Test
    void turnOffThenUndoRestoresOnOnlyIfItWasOn() {
        ManagedDevice on = light("a", true);
        ManagedDevice off = light("b", false);
        TurnOffCommand a = new TurnOffCommand(on);
        TurnOffCommand b = new TurnOffCommand(off);

        a.execute();
        b.execute();
        a.undo();
        b.undo();

        assertThat(on.getStatus()).isEqualTo(DeviceStatus.ONLINE);
        assertThat(off.getStatus()).isEqualTo(DeviceStatus.OFF);
    }

    @Test
    void applySettingsRemembersTheOldBrightness() {
        ManagedDevice l = light("l", true);
        l.applySetting("brightness", 70);
        ApplySettingsCommand cmd = new ApplySettingsCommand(l, Map.of("brightness", 20));

        cmd.execute();
        assertThat(((Number) l.getReadings().get("brightness")).intValue()).isEqualTo(20);
        cmd.undo();
        assertThat(((Number) l.getReadings().get("brightness")).intValue()).isEqualTo(70);
    }

    @Test
    void macroUndoRunsInReverseOrder() {
        ManagedDevice a = light("a", true);
        ManagedDevice b = light("b", true);
        MacroCommand macro = new MacroCommand("Both off",
                List.of(new TurnOffCommand(a), new TurnOffCommand(b)));

        macro.execute();
        assertThat(a.getStatus()).isEqualTo(DeviceStatus.OFF);
        assertThat(b.getStatus()).isEqualTo(DeviceStatus.OFF);
        macro.undo();
        assertThat(a.getStatus()).isEqualTo(DeviceStatus.ONLINE);
        assertThat(b.getStatus()).isEqualTo(DeviceStatus.ONLINE);
        assertThat(macro.describe()).isEqualTo("Both off");
    }

    @Test
    void failingMacroRollsBackWhatAlreadyRan() {
        ManagedDevice ok = light("ok", false);
        ManagedDevice broken = light("broken", false);
        broken.reportFault("dead");
        MacroCommand scene = new MacroCommand("Scene", List.of(new TurnOnCommand(ok), new TurnOnCommand(broken)));

        assertThatThrownBy(scene::execute).isInstanceOf(DeviceUnavailableException.class);

        assertThat(ok.getStatus()).isEqualTo(DeviceStatus.OFF); // the first step was rolled back
    }

    @Test
    void invokerUndoAndRedo() {
        CommandInvoker invoker = new CommandInvoker(open);
        ManagedDevice l = light("l", false);

        invoker.run("u", "home", new TurnOnCommand(l), List.of("l"));
        assertThat(l.getStatus()).isEqualTo(DeviceStatus.ONLINE);

        assertThat(invoker.undo("u", "home")).contains("turn on l");
        assertThat(l.getStatus()).isEqualTo(DeviceStatus.OFF);
        assertThat(invoker.redoSize("home")).isEqualTo(1);

        assertThat(invoker.redo("u", "home")).contains("turn on l");
        assertThat(l.getStatus()).isEqualTo(DeviceStatus.ONLINE);
        assertThat(invoker.history("home")).hasSize(1);
    }

    @Test
    void undoWithNothingToUndoReturnsEmpty() {
        CommandInvoker invoker = new CommandInvoker(open);
        assertThat(invoker.undo("u", "home")).isEmpty();
        assertThat(invoker.redo("u", "home")).isEmpty();
    }

    @Test
    void aNewActionClearsTheRedoChain() {
        CommandInvoker invoker = new CommandInvoker(open);
        ManagedDevice l = light("l", false);

        invoker.run("u", "home", new TurnOnCommand(l), List.of("l"));
        invoker.undo("u", "home");
        invoker.run("u", "home", new TurnOnCommand(l), List.of("l"));

        assertThat(invoker.redoSize("home")).isZero();
        assertThat(invoker.redo("u", "home")).isEmpty();
    }

    @Test
    void commandsThatTouchNoDeviceAreNotRecorded() {
        CommandInvoker invoker = new CommandInvoker(open);

        invoker.run("u", "home", new MacroCommand("Nothing", List.of()), List.of());

        assertThat(invoker.history("home")).isEmpty();
    }

    @Test
    void historyIsNewestFirstAndCapped() {
        CommandInvoker invoker = new CommandInvoker(open);
        ManagedDevice l = light("l", false);

        for (int i = 0; i < CommandInvoker.MAX_HISTORY + 10; i++) {
            invoker.run("u", "home", i % 2 == 0 ? new TurnOnCommand(l) : new TurnOffCommand(l), List.of("l"));
        }

        assertThat(invoker.history("home")).hasSize(CommandInvoker.MAX_HISTORY);
        assertThat(invoker.history("home").get(0).userId()).isEqualTo("u");
    }

    @Test
    void historiesOfDifferentHomesAreSeparate() {
        CommandInvoker invoker = new CommandInvoker(open);
        ManagedDevice l = light("l", false);

        invoker.run("u", "home-a", new TurnOnCommand(l), List.of("l"));

        assertThat(invoker.history("home-a")).hasSize(1);
        assertThat(invoker.history("home-b")).isEmpty();
        assertThat(invoker.undo("u", "home-b")).isEmpty();
    }
}
