package com.nexahome.entity;

import com.nexahome.enums.DeviceStatus;
import com.nexahome.enums.TriggerType;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
public class RuleEntity {
    @Id private String id;
    private String homeId;
    private String name;
    private boolean enabled = true;
    private long cooldownSeconds;
    private String triggerDeviceId;
    private String triggerMetric;
    private String triggerOperator;
    private double triggerThreshold;
    @Enumerated(EnumType.STRING)
    private TriggerType triggerType;
    @Enumerated(EnumType.STRING)
    private DeviceStatus triggerStatus;
    private String triggerTime;
    private String triggerDays; // comma separated

    @ElementCollection(fetch = FetchType.EAGER)
    private List<ActionSpec> actions = new ArrayList<>();
    @ElementCollection(fetch = FetchType.EAGER)
    private List<ConditionSpec> conditions = new ArrayList<>();

    public RuleEntity() {}
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getHomeId() { return homeId; }
    public void setHomeId(String homeId) { this.homeId = homeId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public long getCooldownSeconds() { return cooldownSeconds; }
    public void setCooldownSeconds(long cooldownSeconds) { this.cooldownSeconds = cooldownSeconds; }
    public String getTriggerDeviceId() { return triggerDeviceId; }
    public void setTriggerDeviceId(String triggerDeviceId) { this.triggerDeviceId = triggerDeviceId; }
    public String getTriggerMetric() { return triggerMetric; }
    public void setTriggerMetric(String triggerMetric) { this.triggerMetric = triggerMetric; }
    public String getTriggerOperator() { return triggerOperator; }
    public void setTriggerOperator(String triggerOperator) { this.triggerOperator = triggerOperator; }
    public double getTriggerThreshold() { return triggerThreshold; }
    public void setTriggerThreshold(double triggerThreshold) { this.triggerThreshold = triggerThreshold; }
    // rules saved before this column existed are sensor rules
    public TriggerType getTriggerType() { return triggerType == null ? TriggerType.SENSOR : triggerType; }
    public void setTriggerType(TriggerType triggerType) { this.triggerType = triggerType; }
    public DeviceStatus getTriggerStatus() { return triggerStatus; }
    public void setTriggerStatus(DeviceStatus triggerStatus) { this.triggerStatus = triggerStatus; }
    public String getTriggerTime() { return triggerTime; }
    public void setTriggerTime(String triggerTime) { this.triggerTime = triggerTime; }
    public String getTriggerDays() { return triggerDays; }
    public void setTriggerDays(String triggerDays) { this.triggerDays = triggerDays; }
    public List<ActionSpec> getActions() { return actions; }
    public void setActions(List<ActionSpec> actions) { this.actions = actions == null ? new ArrayList<>() : new ArrayList<>(actions); }
    public List<ConditionSpec> getConditions() { return conditions; }
    public void setConditions(List<ConditionSpec> conditions) { this.conditions = conditions == null ? new ArrayList<>() : new ArrayList<>(conditions); }
}
