package com.nexahome.service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.springframework.stereotype.Service;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.command.ApplySettingsCommand;
import com.nexahome.command.CommandInvoker;
import com.nexahome.command.DeviceCommand;
import com.nexahome.command.TurnOffCommand;
import com.nexahome.command.TurnOnCommand;
import com.nexahome.dto.DeviceDtos.AddDeviceRequest;
import com.nexahome.dto.DeviceDtos.DeviceDto;
import com.nexahome.dto.DeviceDtos.StatusChangeDto;
import com.nexahome.dto.DeviceDtos.VendorCatalogEntry;
import com.nexahome.enums.Role;
import com.nexahome.simulator.SensorSimulator;

@Service
public class HomeService {
    private static final int MAX_HISTORY = 200;

    private final HouseholdService households;
    private final DeviceRegistry devices;
    private final CommandInvoker invoker;
    private final TopologyService topology;
    private final SensorSimulator simulator;

    public HomeService(HouseholdService households, DeviceRegistry devices, CommandInvoker invoker,
                       TopologyService topology, SensorSimulator simulator) {
        this.households = households;
        this.devices = devices;
        this.invoker = invoker;
        this.topology = topology;
        this.simulator = simulator;
    }

    public List<DeviceDto> listDevices(String userId, String homeId) {
        households.requireMember(userId, homeId);
        return devices.listByHome(homeId).stream().map(DeviceDto::from).toList();
    }

    public DeviceDto getDevice(String userId, String deviceId) {
        ManagedDevice device = devices.require(deviceId);
        households.requireMember(userId, device.getHomeId());
        return DeviceDto.from(device);
    }

    public List<StatusChangeDto> statusHistory(String userId, String deviceId, int limit) {
        households.requireMember(userId, devices.require(deviceId).getHomeId());
        if (limit < 1 || limit > MAX_HISTORY) {
            throw new IllegalArgumentException("limit must be 1-" + MAX_HISTORY);
        }
        return devices.statusHistory(deviceId, limit);
    }

    public List<VendorCatalogEntry> vendorCatalog() {
        return devices.catalog();
    }

    public DeviceDto addDevice(String userId, String homeId, AddDeviceRequest req) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        if (req.roomId() != null && !req.roomId().isBlank()) {
            topology.requireRoom(homeId, req.roomId());
        }
        ManagedDevice device = devices.register(homeId, req.vendor(), req.kind(), req.name().trim(), req.roomId(),
                req.params());
        return DeviceDto.from(device);
    }

    public void removeDevice(String userId, String deviceId) {
        ManagedDevice device = devices.require(deviceId);
        households.requireRole(userId, device.getHomeId(), Role.OWNER);
        devices.remove(deviceId);
    }

    public DeviceDto turnOn(String userId, String deviceId) {
        return act(userId, deviceId, TurnOnCommand::new);
    }

    public DeviceDto turnOff(String userId, String deviceId) {
        return act(userId, deviceId, TurnOffCommand::new);
    }

    public DeviceDto updateSettings(String userId, String deviceId, Map<String, Object> settings) {
        if (settings == null || settings.isEmpty()) {
            throw new IllegalArgumentException("Send at least one setting, e.g. {\"brightness\": 60}");
        }
        return act(userId, deviceId, d -> new ApplySettingsCommand(d, settings));
    }

    public DeviceDto reportFault(String userId, String deviceId, String reason) {
        ManagedDevice device = requireControl(userId, deviceId);
        device.reportFault(reason == null || reason.isBlank() ? "reported a fault" : reason.trim());
        return DeviceDto.from(device);
    }

    public DeviceDto goOffline(String userId, String deviceId) {
        ManagedDevice device = requireControl(userId, deviceId);
        device.goOffline();
        return DeviceDto.from(device);
    }

    public DeviceDto reconnect(String userId, String deviceId) {
        ManagedDevice device = requireControl(userId, deviceId);
        device.reconnect();
        return DeviceDto.from(device);
    }

    public DeviceDto simulateReading(String userId, String deviceId, String metric, double value) {
        ManagedDevice device = requireControl(userId, deviceId);
        simulator.force(device, metric, value);
        return DeviceDto.from(device);
    }

    private ManagedDevice requireControl(String userId, String deviceId) {
        ManagedDevice device = devices.require(deviceId);
        households.requireRole(userId, device.getHomeId(), Role.OWNER, Role.MEMBER);
        return device;
    }

    private DeviceDto act(String userId, String deviceId, Function<ManagedDevice, DeviceCommand> factory) {
        ManagedDevice device = devices.require(deviceId);
        invoker.run(userId, device.getHomeId(), factory.apply(device), List.of(deviceId));
        return DeviceDto.from(device);
    }
}
