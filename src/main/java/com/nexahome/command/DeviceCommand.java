package com.nexahome.command;

// Command pattern (Nejar)
public interface DeviceCommand {
    void execute();

    void undo();

    String describe();
}
