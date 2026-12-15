package com.nexahome.service;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.command.*;
import com.nexahome.composite.ComponentGroup;
import com.nexahome.dto.SceneDtos.*;
import com.nexahome.entity.Scene;
import com.nexahome.entity.SceneStep;
import com.nexahome.enums.DeviceKind;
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

    /** Good Night: all lights and air conditioners off. */
    public void goodNight(String userId, String homeId) {
        households.requireMember(userId, homeId);
        List<ManagedDevice> targets = tree.build(homeId).get(homeId).devices().stream()
                .filter(d -> d.getKind() == DeviceKind.LIGHT || d.getKind() == DeviceKind.CLIMATE)
                .toList();
        turnOff(userId, homeId, "Good Night", targets);
    }

    /** areaId is a group, room, floor or home id. */
    public void areaOff(String userId, String homeId, String areaId) {
        households.requireMember(userId, homeId);
        ComponentGroup area = findArea(homeId, areaId);
        turnOff(userId, homeId, "Turn off " + area.name(), area.devices());
    }

    /** Turns on every device in the area that is currently off. Faulty and offline devices are skipped. */
    public void areaOn(String userId, String homeId, String areaId) {
        households.requireMember(userId, homeId);
        ComponentGroup area = findArea(homeId, areaId);
        List<ManagedDevice> targets = area.devices().stream()
                .filter(d -> d.getStatus() == DeviceStatus.OFF).toList();
        List<DeviceCommand> commands = targets.stream().<DeviceCommand>map(TurnOnCommand::new).toList();
        invoker.run(userId, homeId, new MacroCommand("Turn on " + area.name(), commands),
                targets.stream().map(ManagedDevice::getId).toList());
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

    public SceneDetailDto get(String userId, String homeId, String sceneId) {
        households.requireMember(userId, homeId);
        Scene scene = findScene(homeId, sceneId);
        return new SceneDetailDto(scene.getId(), scene.getName(), scene.getSteps().stream()
                .map(st -> new StepDto(st.getDeviceId(), st.getAction(), st.getSettingKey(), st.getSettingValue()))
                .toList());
    }

    public void delete(String userId, String homeId, String sceneId) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        scenes.delete(findScene(homeId, sceneId));
    }

    private Scene findScene(String homeId, String sceneId) {
        return scenes.findById(sceneId).filter(sc -> sc.getHomeId().equals(homeId))
                .orElseThrow(() -> new NotFoundException("Scene", sceneId));
    }

    public SceneDto create(String userId, String homeId, SceneRequest req) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        List<SceneStep> steps = req.steps().stream().map(s -> {
            if (!homeId.equals(devices.require(s.deviceId()).getHomeId())) {
                throw new IllegalArgumentException("Device is not in this home: " + s.deviceId());
            }
            if (s.action() == SceneStep.Action.SET && (s.settingKey() == null || s.settingValue() == null)) {
                throw new IllegalArgumentException("SET needs settingKey and settingValue");
            }
            return new SceneStep(s.deviceId(), s.action(), s.settingKey(), s.settingValue());
        }).toList();
        Scene scene = scenes.save(new Scene(UUID.randomUUID().toString(), homeId, req.name().trim(), steps));
        return new SceneDto(scene.getId(), scene.getName(), steps.size());
    }

    public void run(String userId, String homeId, String sceneId) {
        households.requireMember(userId, homeId);
        Scene scene = findScene(homeId, sceneId);
        Map<String, ManagedDevice> current = new java.util.HashMap<>();
        devices.listByHome(homeId).forEach(d -> current.put(d.getId(), d));

        List<DeviceCommand> commands = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (SceneStep step : scene.getSteps()) {
            ManagedDevice device = current.get(step.getDeviceId());
            if (device == null || device.getStatus() == DeviceStatus.OFFLINE) continue; // skip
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

    public UndoResult undo(String userId, String homeId) {
        households.requireMember(userId, homeId);
        var undone = invoker.undo(userId, homeId);
        return new UndoResult(undone.isPresent(), undone.orElse(null));
    }

    public UndoResult redo(String userId, String homeId) {
        households.requireMember(userId, homeId);
        var redone = invoker.redo(userId, homeId);
        return new UndoResult(redone.isPresent(), redone.orElse(null));
    }

    /** Newest first. */
    public List<HistoryDto> history(String userId, String homeId) {
        households.requireMember(userId, homeId);
        return invoker.history(homeId).stream()
                .map(h -> new HistoryDto(h.command(), h.userId(), h.at())).toList();
    }

    private void turnOff(String userId, String homeId, String name, List<ManagedDevice> found) {
        List<ManagedDevice> targets = found.stream()
                .filter(d -> d.getStatus() != DeviceStatus.OFFLINE).toList();
        List<DeviceCommand> commands = targets.stream().<DeviceCommand>map(TurnOffCommand::new).toList();
        invoker.run(userId, homeId, new MacroCommand(name, commands),
                targets.stream().map(ManagedDevice::getId).toList());
    }
}
