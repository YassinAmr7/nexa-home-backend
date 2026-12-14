package com.nexahome.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotBlank;

@Embeddable
public class ConditionSpec {
    @NotBlank
    private String type;
    private String deviceId;
    private String metric;
    private String operator;
    // "value" is a reserved word in H2
    @Column(name = "condition_value")
    private Double value;
    private String fromTime;
    private String toTime;
    private Long windowSeconds;
    private Boolean expectRecent;

    public ConditionSpec() {}

    public ConditionSpec(String type, String deviceId, String metric, String operator,
                         Double value, String fromTime, String toTime) {
        this(type, deviceId, metric, operator, value, fromTime, toTime, null, null);
    }

    public ConditionSpec(String type, String deviceId, String metric, String operator,
                         Double value, String fromTime, String toTime,
                         Long windowSeconds, Boolean expectRecent) {
        this.type = type;
        this.deviceId = deviceId;
        this.metric = metric;
        this.operator = operator;
        this.value = value;
        this.fromTime = fromTime;
        this.toTime = toTime;
        this.windowSeconds = windowSeconds;
        this.expectRecent = expectRecent;
    }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    public String getMetric() { return metric; }
    public void setMetric(String metric) { this.metric = metric; }
    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
    public Double getValue() { return value; }
    public void setValue(Double value) { this.value = value; }
    public String getFromTime() { return fromTime; }
    public void setFromTime(String fromTime) { this.fromTime = fromTime; }
    public String getToTime() { return toTime; }
    public void setToTime(String toTime) { this.toTime = toTime; }
    public Long getWindowSeconds() { return windowSeconds; }
    public void setWindowSeconds(Long windowSeconds) { this.windowSeconds = windowSeconds; }
    public Boolean getExpectRecent() { return expectRecent; }
    public void setExpectRecent(Boolean expectRecent) { this.expectRecent = expectRecent; }
}
