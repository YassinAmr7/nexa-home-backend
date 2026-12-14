package com.nexahome.energy;

import java.util.Map;

import com.nexahome.command.DeviceCommand;

// Changes the active policy of a home. It is a command so undo puts the previous policy back.
class SwitchPolicyCommand implements DeviceCommand {
    private final Map<String, EnergyPolicy> activePolicies;
    private final String homeId;
    private final EnergyPolicy next;
    private EnergyPolicy previous;

    SwitchPolicyCommand(Map<String, EnergyPolicy> activePolicies, String homeId, EnergyPolicy next) {
        this.activePolicies = activePolicies;
        this.homeId = homeId;
        this.next = next;
    }

    @Override
    public void execute() {
        previous = activePolicies.put(homeId, next);
    }

    @Override
    public void undo() {
        if (previous == null) {
            activePolicies.remove(homeId);
        } else {
            activePolicies.put(homeId, previous);
        }
    }

    @Override
    public String describe() {
        return "switch to " + next.getName();
    }
}
