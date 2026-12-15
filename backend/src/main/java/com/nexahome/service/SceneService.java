package com.nexahome.service;

import com.nexahome.composite.HomeComponent;
import com.nexahome.adapter.ManagedDevice;
import com.nexahome.command.*;
import com.nexahome.composite.ComponentGroup;
import com.nexahome.dto.SceneDtos.*;
import com.nexahome.entity.Scene;
import com.nexahome.entity.SceneStep;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.enums.Role;
import com.nexahome.exception.NotFoundException;
import com.nexahome.repository.SceneRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class SceneService {
    private final HouseholdService households;
    private final DeviceRegistry devices;
    private final HomeTreeBuilder tree;
    private final CommandInvoker invoker;
    private final SceneRepository scenes;

    public SceneService(HouseholdService households, DeviceRegistry devices, HomeTreeBuilder tree,
                        CommandInvoker invoker, SceneRepository scenes) {
        this.households = households;
        this.devices = devices;
        this.tree = tree;
        this.invoker = invoker;
        this.scenes = scenes;
    }

    public void goodNight(String userId, String homeId) {
        households.requireMember(userId, homeId);
        turnOff(userId, homeId, "Good Night", tree.build(homeId).get(homeId));
    }

    public void areaOff(String userId, String homeId, String areaId) {
        households.requireMember(userId, homeId);
        ComponentGroup area = findArea(homeId, areaId);
        turnOff(userId, homeId, "Turn off " + area.name(), area);
    }

    public void areaOn(String userId, String homeId, String areaId) {
        households.requireMember(userId, homeId);
        ComponentGroup area = findArea(homeId, areaId);
        Map<String, DeviceCommand> batch = new java.util.LinkedHashMap<>();
        area.turnOn(batch);
        runBatch(userId, homeId, "Turn on " + area.name(), batch);
    }

    private ComponentGroup findArea(String homeId, String areaId) {
        ComponentGroup area = tree.build(homeId).get(areaId);
        if (area == null) throw new NotFoundException("Area", areaId);
        return area;
    }

    public List<SceneDto> list(String userId, String homeId) {
        households.requireMember(userId, homeId);
        return scenes.findByHomeId(homeId).stream()
                .map(s -> new SceneDto(s.getId(), s.getName(), s.getSteps().size())).toList();
    }

    public SceneDto create(String userId, String homeId, SceneRequest req) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        List<SceneStep> steps = toSteps(homeId, req);
        Scene scene = scenes.save(new Scene(UUID.randomUUID().toString(), homeId, req.name(), steps));
        return new SceneDto(scene.getId(), scene.getName(), steps.size());
    }

    public SceneDto update(String userId, String homeId, String sceneId, SceneRequest req) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        Scene scene = find(homeId, sceneId);
        List<SceneStep> steps = toSteps(homeId, req);
        scene.update(req.name(), steps);
        scenes.save(scene);
        return new SceneDto(sceneId, req.name(), steps.size());
    }

    public void delete(String userId, String homeId, String sceneId) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        scenes.delete(find(homeId, sceneId));
    }

    public List<CommandInvoker.HistoryItem> history(String userId, String homeId) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        return invoker.history(homeId);
    }

    private Scene find(String homeId, String sceneId) {
        return scenes.findById(sceneId).filter(s -> s.getHomeId().equals(homeId))
                .orElseThrow(() -> new NotFoundException("Scene", sceneId));
    }

    private List<SceneStep> toSteps(String homeId, SceneRequest req) {
        return req.steps().stream().map(s -> {
            if (!homeId.equals(devices.require(s.deviceId()).getHomeId())) {
                throw new IllegalArgumentException("Device is not in this home: " + s.deviceId());
            }
            if (s.action() == SceneStep.Action.SET && (s.settingKey() == null || s.settingValue() == null)) {
                throw new IllegalArgumentException("SET needs settingKey and settingValue");
            }
            return new SceneStep(s.deviceId(), s.action(), s.settingKey(), s.settingValue());
        }).toList();
    }

    public void run(String userId, String homeId, String sceneId) {
        households.requireMember(userId, homeId);
        Scene scene = find(homeId, sceneId);
        Map<String, ManagedDevice> current = new java.util.HashMap<>();
        devices.listByHome(homeId).forEach(d -> current.put(d.getId(), d));

        List<DeviceCommand> commands = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (SceneStep step : scene.getSteps()) {
            ManagedDevice device = current.get(step.getDeviceId());
            if (device == null || device.getStatus() == DeviceStatus.OFFLINE) continue;
            if (device.getStatus() == DeviceStatus.FAULT && step.getAction() != SceneStep.Action.OFF) continue;
            commands.add(switch (step.getAction()) {
                case ON -> new TurnOnCommand(device);
                case OFF -> new TurnOffCommand(device);
                case SET -> new ApplySettingsCommand(device, Map.of(step.getSettingKey(), step.getSettingValue()));
            });
            ids.add(device.getId());
        }
        invoker.run(userId, homeId, new MacroCommand(scene.getName(), commands), ids);
    }

    public boolean undo(String userId, String homeId) {
        households.requireMember(userId, homeId);
        return invoker.undo(userId, homeId);
    }

    private void turnOff(String userId, String homeId, String name, HomeComponent area) {
        Map<String, DeviceCommand> batch = new java.util.LinkedHashMap<>();
        area.turnOff(batch);
        runBatch(userId, homeId, name, batch);
    }

    // One undoable command for the whole batch; nothing to do means no command on the undo stack.
    private void runBatch(String userId, String homeId, String name, Map<String, DeviceCommand> batch) {
        if (batch.isEmpty()) return;
        invoker.run(userId, homeId, new MacroCommand(name, List.copyOf(batch.values())), batch.keySet());
    }
}
