package com.nexahome.proxy;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.command.DeviceCommand;
import com.nexahome.dto.AccessProfile;
import com.nexahome.enums.Role;
import com.nexahome.service.DeviceRegistry;
import com.nexahome.service.HouseholdService;

// Proxy pattern proxy (Adam)
public class DeviceControlProxy implements DeviceController {
    private static final Logger log = LoggerFactory.getLogger(DeviceControlProxy.class);

    private final DeviceController real;
    private final DeviceRegistry devices;
    private final HouseholdService households;
    private final Clock clock;

    public DeviceControlProxy(DeviceController real, DeviceRegistry devices, HouseholdService households, Clock clock) {
        this.real = real;
        this.devices = devices;
        this.households = households;
        this.clock = clock;
    }

    @Override
    public void execute(String userId, DeviceCommand command, String deviceId) {
        checkAccess(userId, command, List.of(deviceId));
        real.execute(userId, command, deviceId);
    }

    @Override
    public void executeAll(String userId, DeviceCommand command, Collection<String> deviceIds) {
        checkAccess(userId, command, deviceIds);
        real.executeAll(userId, command, deviceIds);
    }

    private void checkAccess(String userId, DeviceCommand command, Collection<String> deviceIds) {
        for (String deviceId : deviceIds) {
            ManagedDevice device = devices.require(deviceId);
            Optional<String> denial = denialReason(userId, device);
            if (denial.isPresent()) {
                log.warn("ACCESS DENIED user={} device={} command='{}': {}",
                        userId, deviceId, command.describe(), denial.get());
                throw new AccessDeniedException(denial.get());
            }
        }
        log.info("Access granted user={} devices={} command='{}'", userId, deviceIds, command.describe());
    }

    private Optional<String> denialReason(String userId, ManagedDevice device) {
        if (SystemUser.ID.equals(userId)) {
            return Optional.empty();
        }
        Optional<AccessProfile> found = households.findAccessProfile(userId, device.getHomeId());
        if (found.isEmpty()) {
            return Optional.of("you are not a member of this household");
        }
        AccessProfile profile = found.get();
        if (profile.role() != Role.GUEST) {
            return Optional.empty();
        }
        return guestDenialReason(profile, device);
    }

    private Optional<String> guestDenialReason(AccessProfile guest, ManagedDevice device) {
        if (!guest.roomIds().contains(device.getRoomId())) {
            return Optional.of("guests may not control devices in this room (" + device.getName() + ")");
        }
        if (!guest.deviceIds().isEmpty() && !guest.deviceIds().contains(device.getId())) {
            return Optional.of("guests may not control " + device.getName());
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (!guest.days().isEmpty() && !guest.days().contains(now.getDayOfWeek())) {
            return Optional.of("guest access is not allowed on " + now.getDayOfWeek());
        }
        if (!insideWindow(now.toLocalTime(), guest.windowStart(), guest.windowEnd())) {
            return Optional.of("guest access is only allowed " + guest.windowStart() + " to " + guest.windowEnd());
        }
        return Optional.empty();
    }

    static boolean insideWindow(LocalTime now, LocalTime start, LocalTime end) {
        if (start == null && end == null) {
            return true;
        }
        if (start == null) {
            return now.isBefore(end);
        }
        if (end == null) {
            return !now.isBefore(start);
        }
        if (start.isAfter(end)) {
            return !now.isBefore(start) || now.isBefore(end);
        }
        return !now.isBefore(start) && now.isBefore(end);
    }
}
