package com.nexahome.controller;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nexahome.dto.DeviceDtos.AddDeviceRequest;
import com.nexahome.dto.DeviceDtos.DeviceDto;
import com.nexahome.dto.DeviceDtos.FaultRequest;
import com.nexahome.dto.DeviceDtos.SimulateReadingRequest;
import com.nexahome.dto.DeviceDtos.StatusChangeDto;
import com.nexahome.dto.DeviceDtos.VendorCatalogEntry;
import com.nexahome.service.HomeService;
import com.nexahome.util.CurrentUser;

@RestController
@RequestMapping("/api/v1")
public class DeviceApiController {
    private final HomeService home;

    public DeviceApiController(HomeService home) {
        this.home = home;
    }

    @GetMapping("/vendors")
    public List<VendorCatalogEntry> vendors() {
        return home.vendorCatalog();
    }

    @GetMapping("/homes/{homeId}/devices")
    public List<DeviceDto> list(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId) {
        return home.listDevices(CurrentUser.id(jwt), homeId);
    }

    @PostMapping("/homes/{homeId}/devices")
    @ResponseStatus(HttpStatus.CREATED)
    public DeviceDto add(@AuthenticationPrincipal Jwt jwt, @PathVariable String homeId,
                         @Valid @RequestBody AddDeviceRequest req) {
        return home.addDevice(CurrentUser.id(jwt), homeId, req);
    }

    @GetMapping("/devices/{id}")
    public DeviceDto get(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return home.getDevice(CurrentUser.id(jwt), id);
    }

    @GetMapping("/devices/{id}/history")
    public List<StatusChangeDto> history(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                         @RequestParam(defaultValue = "50") int limit) {
        return home.statusHistory(CurrentUser.id(jwt), id, limit);
    }

    @PatchMapping("/devices/{id}/settings")
    public DeviceDto settings(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                              @RequestBody Map<String, Object> settings) {
        return home.updateSettings(CurrentUser.id(jwt), id, settings);
    }

    @PostMapping("/devices/{id}/on")
    public DeviceDto on(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return home.turnOn(CurrentUser.id(jwt), id);
    }

    @PostMapping("/devices/{id}/off")
    public DeviceDto off(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return home.turnOff(CurrentUser.id(jwt), id);
    }

    @PostMapping("/devices/{id}/readings")
    public DeviceDto simulateReading(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                     @Valid @RequestBody SimulateReadingRequest req) {
        return home.simulateReading(CurrentUser.id(jwt), id, req.metric(), req.value());
    }

    @PostMapping("/devices/{id}/fault")
    public DeviceDto fault(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                           @Valid @RequestBody(required = false) FaultRequest req) {
        return home.reportFault(CurrentUser.id(jwt), id, req == null ? null : req.reason());
    }

    @PostMapping("/devices/{id}/offline")
    public DeviceDto offline(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return home.goOffline(CurrentUser.id(jwt), id);
    }

    @PostMapping("/devices/{id}/reconnect")
    public DeviceDto reconnect(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return home.reconnect(CurrentUser.id(jwt), id);
    }

    @DeleteMapping("/devices/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        home.removeDevice(CurrentUser.id(jwt), id);
    }
}
