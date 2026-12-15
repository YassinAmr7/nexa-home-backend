package com.nexahome.command;

import com.nexahome.exception.NotFoundException;
import com.nexahome.proxy.DeviceController;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Invoker of the Command pattern. Runs commands through the Proxy and keeps, per home,
 * an undo history (newest first) and a redo stack.
 */
@Component
public class CommandInvoker {
    /** How many steps of history a home keeps. */
    public static final int MAX_HISTORY = 50;

    /** One line of the history, for the UI. */
    public record HistoryItem(String command, String userId, Instant at) { }

    private record Entry(DeviceCommand command, List<String> deviceIds, String userId, Instant at) {
        HistoryItem toItem() { return new HistoryItem(command.describe(), userId, at); }
    }

    private final DeviceController controller;
    private final Map<String, Deque<Entry>> history = new HashMap<>();
    private final Map<String, Deque<Entry>> redoable = new HashMap<>();

    public CommandInvoker(DeviceController controller) { this.controller = controller; }

    /** Runs a command. A command that touches no device is ignored, so it never clutters the history. */
    public synchronized void run(String userId, String homeId, DeviceCommand command,
                                 Collection<String> deviceIds) {
        if (deviceIds.isEmpty()) return;
        controller.executeAll(userId, command, deviceIds); // throws if not allowed
        Deque<Entry> stack = history.computeIfAbsent(homeId, id -> new ArrayDeque<>());
        stack.push(new Entry(command, List.copyOf(deviceIds), userId, Instant.now()));
        while (stack.size() > MAX_HISTORY) stack.removeLast();
        redoable.remove(homeId); // a new action ends the old redo chain
    }

    /** Undoes the newest step. Returns what was undone, or empty when there is nothing to undo. */
    public synchronized Optional<String> undo(String userId, String homeId) {
        Deque<Entry> stack = history.get(homeId);
        if (stack == null || stack.isEmpty()) return Optional.empty();
        Entry last = stack.peek();
        try {
            controller.executeAll(userId, reverseOf(last.command()), last.deviceIds());
        } catch (NotFoundException e) {
            stack.pop(); // a device was removed, so this step can never be undone
            throw e;
        }
        stack.pop(); // only after it succeeded
        redoable.computeIfAbsent(homeId, id -> new ArrayDeque<>()).push(last);
        return Optional.of(last.command().describe());
    }

    /** Runs the step that was just undone again. Returns what was redone, or empty when there is nothing. */
    public synchronized Optional<String> redo(String userId, String homeId) {
        Deque<Entry> stack = redoable.get(homeId);
        if (stack == null || stack.isEmpty()) return Optional.empty();
        Entry next = stack.peek();
        try {
            controller.executeAll(userId, next.command(), next.deviceIds());
        } catch (NotFoundException e) {
            stack.pop();
            throw e;
        }
        stack.pop();
        history.computeIfAbsent(homeId, id -> new ArrayDeque<>()).push(next);
        return Optional.of(next.command().describe());
    }

    /** Newest step first. */
    public synchronized List<HistoryItem> history(String homeId) {
        return history.getOrDefault(homeId, new ArrayDeque<>()).stream().map(Entry::toItem).toList();
    }

    public synchronized int redoSize(String homeId) {
        return redoable.getOrDefault(homeId, new ArrayDeque<>()).size();
    }

    // The controller only calls execute(), so wrap undo() to have it permission-checked too
    private DeviceCommand reverseOf(DeviceCommand original) {
        return new DeviceCommand() {
            @Override public void execute() { original.undo(); }
            @Override public void undo() { original.execute(); }
            @Override public String describe() { return "Undo: " + original.describe(); }
        };
    }
}
