package com.nexahome.energy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.command.CommandInvoker;
import com.nexahome.command.DeviceCommand;
import com.nexahome.command.MacroCommand;
import com.nexahome.composite.HomeComponent;
import com.nexahome.dto.EnergyDtos.ConsumerDto;
import com.nexahome.dto.EnergyDtos.PolicyEstimate;
import com.nexahome.dto.EnergyDtos.TopConsumersDto;
import com.nexahome.enums.Role;
import com.nexahome.service.HomeTreeBuilder;
import com.nexahome.service.HouseholdService;

@Service
public class EnergyManager {
    private static final String DEFAULT_POLICY = "COMFORT";
    private static final int TOP_CONSUMERS = 5;

    private final Map<String, EnergyPolicy> policies = new LinkedHashMap<>();
    private final Map<String, EnergyPolicy> activePolicies = new ConcurrentHashMap<>();
    private final HouseholdService households;
    private final HomeTreeBuilder tree;
    private final CommandInvoker invoker;
    private final double tariffPerKwh;

    public EnergyManager(List<EnergyPolicy> available, HouseholdService households, HomeTreeBuilder tree,
                         CommandInvoker invoker, @Value("${nexa.energy.tariff-egp-per-kwh:1.68}") double tariffPerKwh) {
        available.forEach(policy -> policies.put(policy.getName(), policy));
        this.households = households;
        this.tree = tree;
        this.invoker = invoker;
        this.tariffPerKwh = tariffPerKwh;
    }

    public List<String> availablePolicies() {
        return List.copyOf(policies.keySet());
    }

    public EnergyPolicy getPolicy(String userId, String homeId) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        return activePolicies.getOrDefault(homeId, policies.get(DEFAULT_POLICY));
    }

    public EnergyPolicy setPolicy(String userId, String homeId, String name) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        EnergyPolicy policy = policies.get(name.toUpperCase());
        if (policy == null) {
            throw new IllegalArgumentException("Unknown policy '" + name + "', use one of " + availablePolicies());
        }
        activePolicies.put(homeId, policy);
        apply(userId, homeId, policy);
        return policy;
    }

    public List<PolicyEstimate> compare(String userId, String homeId) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        List<ManagedDevice> devices = homeDevices(homeId);
        double baseline = policies.get(DEFAULT_POLICY).estimateDailyKwh(devices);
        return policies.values().stream()
                .map(policy -> estimate(policy, devices, baseline))
                .sorted(Comparator.comparingDouble(PolicyEstimate::dailyKwh).reversed())
                .toList();
    }

    public TopConsumersDto topConsumers(String userId, String homeId) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        HomeComponent home = tree.build(homeId).get(homeId);
        List<ConsumerDto> consumers = home.devices().stream()
                .sorted(Comparator.comparingDouble(ManagedDevice::getCurrentPowerWatts).reversed())
                .limit(TOP_CONSUMERS)
                .map(d -> new ConsumerDto(d.getId(), d.getName(), round(d.getCurrentPowerWatts())))
                .toList();
        return new TopConsumersDto(round(home.powerWatts()), consumers);
    }

    private void apply(String userId, String homeId, EnergyPolicy policy) {
        List<DeviceCommand> commands = new ArrayList<>();
        List<String> deviceIds = new ArrayList<>();
        for (ManagedDevice device : homeDevices(homeId)) {
            policy.commandFor(device).ifPresent(command -> {
                commands.add(command);
                deviceIds.add(device.getId());
            });
        }
        if (!commands.isEmpty()) {
            invoker.run(userId, homeId, new MacroCommand(policy.getName() + " policy", commands), deviceIds);
        }
    }

    private PolicyEstimate estimate(EnergyPolicy policy, List<ManagedDevice> devices, double baselineKwh) {
        double kwh = policy.estimateDailyKwh(devices);
        double saved = baselineKwh - kwh;
        return new PolicyEstimate(policy.getName(), round(kwh), round(kwh * tariffPerKwh), round(saved),
                round(saved * tariffPerKwh));
    }

    private List<ManagedDevice> homeDevices(String homeId) {
        return tree.build(homeId).get(homeId).devices();
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
