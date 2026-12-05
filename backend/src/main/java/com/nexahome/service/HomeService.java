package com.nexahome.service;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.springframework.stereotype.Service;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.adapter.SmartDevice;
import com.nexahome.dto.DeviceDtos.AddDeviceRequest;
import com.nexahome.dto.DeviceDtos.DeviceDto;
import com.nexahome.dto.DeviceDtos.VendorCatalogEntry;
import com.nexahome.enums.Role;

@Service
public class HomeService {
    private final HouseholdService households;
    private final DeviceRegistry devices;

    public HomeService(HouseholdService households, DeviceRegistry devices) {
        this.households = households;
        this.devices = devices;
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

    public List<VendorCatalogEntry> vendorCatalog() {
        return devices.catalog();
    }

    // TODO: validate roomId against the topology once Nejar's module is merged
    public DeviceDto addDevice(String userId, String homeId, AddDeviceRequest req) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);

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
        return act(userId, deviceId, SmartDevice::turnOn);
    }

    public DeviceDto turnOff(String userId, String deviceId) {
        return act(userId, deviceId, SmartDevice::turnOff);
    }

    public DeviceDto updateSettings(String userId, String deviceId, Map<String, Object> settings) {
        if (settings == null || settings.isEmpty()) {
            throw new IllegalArgumentException("Send at least one setting, e.g. {\"brightness\": 60}");
        }
        return act(userId, deviceId, d -> settings.forEach(d::applySetting));
    }

    // TODO: run this through CommandInvoker + DeviceControlProxy (guests are not restricted yet)
    private DeviceDto act(String userId, String deviceId, Consumer<SmartDevice> action) {
        ManagedDevice device = devices.require(deviceId);
        households.requireMember(userId, device.getHomeId());
        action.accept(device);
        return DeviceDto.from(device);
    }
}
