package com.nexahome.command;

import java.time.Instant;
import com.nexahome.exception.NotFoundException;
import com.nexahome.proxy.DeviceController;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Runs commands through the Proxy and keeps one undo history per home. */
@Component
public class CommandInvoker {
    private record Entry(DeviceCommand command, List<String> deviceIds, String userId, Instant at) { }
    public record HistoryItem(String description, String userId, Instant at, List<String> deviceIds) { }

    private final DeviceController controller;
    private final Map<String, Deque<Entry>> history = new HashMap<>();

    public CommandInvoker(DeviceController controller) { this.controller = controller; }

    public synchronized void run(String userId, String homeId, DeviceCommand command,
                                 Collection<String> deviceIds) {
        controller.executeAll(userId, command, deviceIds); // throws if not allowed
        history.computeIfAbsent(homeId, id -> new ArrayDeque<>())
                .push(new Entry(command, List.copyOf(deviceIds), userId, Instant.now()));
    }

    /** Newest first. Only commands that can still be undone. */
    public synchronized List<HistoryItem> history(String homeId) {
        Deque<Entry> stack = history.getOrDefault(homeId, new ArrayDeque<>());
        return stack.stream()
                .map(e -> new HistoryItem(e.command().describe(), e.userId(), e.at(), e.deviceIds()))
                .toList();
    }

    /** Returns false when there is nothing to undo. */
    public synchronized boolean undo(String userId, String homeId) {
        Deque<Entry> stack = history.get(homeId);
        if (stack == null || stack.isEmpty()) return false;
        Entry last = stack.peek();
        try {
            controller.executeAll(userId, reverseOf(last.command()), last.deviceIds());
        } catch (NotFoundException e) {
            stack.pop(); // a device was removed, so this step can never be undone
            throw e;
        }
        stack.pop(); // only after it succeeded
        return true;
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
