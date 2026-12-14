package com.nexahome.service;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.builder.RuleEngine;
import com.nexahome.dto.DeviceDtos.DeviceDto;
import com.nexahome.dto.DeviceDtos.KindOffer;
import com.nexahome.dto.DeviceDtos.StatusChangeDto;
import com.nexahome.dto.DeviceDtos.VendorCatalogEntry;
import com.nexahome.entity.DeviceEntity;
import com.nexahome.entity.DeviceStatusChange;
import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.Vendor;
import com.nexahome.exception.NotFoundException;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.factory.VendorDeviceFactory;
import com.nexahome.repository.DeviceRepository;
import com.nexahome.repository.DeviceStatusChangeRepository;
import com.nexahome.repository.ReadingSubscriptionRepository;

@Component
public class DeviceRegistry {
    private static final Logger log = LoggerFactory.getLogger(DeviceRegistry.class);

    private final Map<Vendor, VendorDeviceFactory> factories = new EnumMap<>(Vendor.class);
    private final Map<String, ManagedDevice> devices = new ConcurrentHashMap<>();
    private final DeviceRepository repository;
    private final DeviceStatusChangeRepository statusChanges;
    private final LiveFeedPublisher feed;
    private final AlertService alerts;
    private final ReadingSubscriptionRepository subscriptions;
    private final RuleEngine rules;

    public DeviceRegistry(List<VendorDeviceFactory> factoryList, DeviceRepository repository,
                          DeviceStatusChangeRepository statusChanges, LiveFeedPublisher feed, AlertService alerts,
                          ReadingSubscriptionRepository subscriptions, RuleEngine rules) {
        factoryList.forEach(f -> factories.put(f.vendor(), f));
        this.repository = repository;
        this.statusChanges = statusChanges;
        this.feed = feed;
        this.alerts = alerts;
        this.subscriptions = subscriptions;
        this.rules = rules;
    }

    // rebuild the live device objects from the saved rows
    @PostConstruct
    void loadSavedDevices() {
        for (DeviceEntity e : repository.findAll()) {
            try {
                ManagedDevice device = factoryFor(e.getVendor()).create(e.getKind(),
                        new DeviceSpec(e.getId(), e.getHouseholdId(), e.getName(), e.getRoomId(), e.getSettings()));
                device.restore(e.getSettings(), e.getStatus(), e.getStatusMessage());
                track(device);
            } catch (RuntimeException ex) {
                log.warn("Could not rebuild device {} ({} {}): {}", e.getId(), e.getVendor(), e.getKind(), ex.getMessage());
            }
        }
        log.info("Loaded {} devices", devices.size());
    }

    public ManagedDevice register(String homeId, Vendor vendor, DeviceKind kind, String name, String roomId,
                                  Map<String, String> params) {
        return register(null, homeId, vendor, kind, name, roomId, params);
    }

    public ManagedDevice register(String id, String homeId, Vendor vendor, DeviceKind kind, String name, String roomId,
                                  Map<String, String> params) {
        String deviceId = id != null ? id : UUID.randomUUID().toString();
        ManagedDevice device = factoryFor(vendor).create(kind, new DeviceSpec(deviceId, homeId, name, roomId, params));
        DeviceEntity entity = new DeviceEntity(deviceId, homeId, vendor, kind, name, roomId);
        entity.capture(device);
        repository.save(entity);
        recordStatus(device);
        track(device);
        feed.publishDeviceStatus(homeId, DeviceDto.from(device));
        return device;
    }

    public void remove(String deviceId) {
        ManagedDevice device = require(deviceId);
        device.setChangeListener(null);
        devices.remove(deviceId);
        repository.deleteById(deviceId);
        statusChanges.deleteByDeviceId(deviceId);
        subscriptions.deleteByDeviceId(deviceId);
    }

    public List<StatusChangeDto> statusHistory(String deviceId, int limit) {
        return statusChanges.findByDeviceIdOrderByIdDesc(deviceId, Limit.of(limit)).stream()
                .map(StatusChangeDto::from)
                .toList();
    }

    public Optional<ManagedDevice> find(String deviceId) {
        return Optional.ofNullable(devices.get(deviceId));
    }

    public ManagedDevice require(String deviceId) {
        return find(deviceId).orElseThrow(() -> new NotFoundException("Device", deviceId));
    }

    public List<ManagedDevice> listByHome(String homeId) {
        return devices.values().stream()
                .filter(d -> d.getHomeId().equals(homeId))
                .sorted(Comparator.comparing(ManagedDevice::getRoomId).thenComparing(ManagedDevice::getName))
                .toList();
    }

    public Collection<ManagedDevice> all() {
        return List.copyOf(devices.values());
    }

    public List<VendorCatalogEntry> catalog() {
        return factories.values().stream()
                .map(f -> new VendorCatalogEntry(f.vendor().name(), f.vendor().getDisplayName(),
                        Arrays.stream(DeviceKind.values())
                                .map(k -> new KindOffer(k, f.supportedKinds().contains(k)))
                                .toList()))
                .toList();
    }

    private VendorDeviceFactory factoryFor(Vendor vendor) {
        VendorDeviceFactory factory = factories.get(vendor);
        if (factory == null) {
            throw new IllegalArgumentException("No factory registered for vendor " + vendor);
        }
        return factory;
    }

    private void track(ManagedDevice device) {
        device.setChangeListener(this::onDeviceChanged);
        devices.put(device.getId(), device);
    }

    private void recordStatus(ManagedDevice device) {
        statusChanges.save(new DeviceStatusChange(device.getId(), device.getStatus(), device.getStatusMessage()));
    }

    // called by every device when it changes: save it, push it to the frontend and check for alerts
    private void onDeviceChanged(ManagedDevice device) {
        repository.findById(device.getId()).ifPresent(entity -> {
            if (entity.getStatus() != device.getStatus()) {
                recordStatus(device);
                rules.deviceStatusChanged(device.getHomeId(), device.getId(), device.getName(), device.getStatus());
            }
            entity.capture(device);
            repository.save(entity);
        });
        feed.publishDeviceStatus(device.getHomeId(), DeviceDto.from(device));
        alerts.onDeviceChanged(device);
    }
}
