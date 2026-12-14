package com.nexahome.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.entity.DeviceStatusChange;
import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.enums.Vendor;

public final class DeviceDtos {
    private DeviceDtos() {
    }

    public record DeviceDto(
            String id,
            String homeId,
            String name,
            String vendor,
            String vendorName,
            DeviceKind kind,
            String roomId,
            DeviceStatus status,
            String statusMessage,
            double powerWatts,
            Map<String, Object> readings) {
        public static DeviceDto from(ManagedDevice d) {
            Vendor vendor = Vendor.valueOf(d.getVendor());
            return new DeviceDto(d.getId(), d.getHomeId(), d.getName(), vendor.name(), vendor.getDisplayName(),
                    d.getKind(), d.getRoomId(), d.getStatus(), d.getStatusMessage(),
                    Math.round(d.getCurrentPowerWatts() * 10.0) / 10.0, d.getReadings());
        }
    }

    public record AddDeviceRequest(
            @NotNull Vendor vendor,
            @NotNull DeviceKind kind,
            @NotBlank @Size(max = 60) String name,
            @NotBlank String roomId,
            Map<String, String> params) {
    }

    public record FaultRequest(@Size(max = 120) String reason) {
    }

    public record SimulateReadingRequest(@NotBlank String metric, @NotNull Double value) {
    }

    public record StatusChangeDto(DeviceStatus status, String message, Instant changedAt) {
        public static StatusChangeDto from(DeviceStatusChange c) {
            return new StatusChangeDto(c.getStatus(), c.getMessage(), c.getChangedAt());
        }
    }

    public record KindOffer(DeviceKind kind, boolean offered) {
    }

    public record VendorCatalogEntry(String vendor, String displayName, List<KindOffer> kinds) {
    }
}
