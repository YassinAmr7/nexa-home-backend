package com.nexahome.command;

import java.util.ArrayList;
import java.util.List;

/** Many commands that act as one: this is a scene. */
public class MacroCommand implements DeviceCommand {
    private final String name;
    private final List<DeviceCommand> commands;

    public MacroCommand(String name, List<DeviceCommand> commands) {
        this.name = name;
        this.commands = List.copyOf(commands);
    }

    @Override
    public void execute() {
        List<DeviceCommand> done = new ArrayList<>();
        try {
            for (DeviceCommand command : commands) {
                command.execute();
                done.add(command);
            }
        } catch (RuntimeException e) {
            done.reversed().forEach(DeviceCommand::undo); // no half-run scenes
            throw e;
        }
    }

    @Override
    public void undo() { commands.reversed().forEach(DeviceCommand::undo); }

    @Override
    public String describe() { return name; }
}
