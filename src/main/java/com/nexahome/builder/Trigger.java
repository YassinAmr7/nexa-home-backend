package com.nexahome.builder;
import com.nexahome.dto.*;

public class Trigger {
    private final String deviceId;
    private final String metric ;
    private final double threshold;
    private final Operator operator;

    public Trigger (String deviceId , String metric , double threshold , Operator op){
        this.deviceId = deviceId;
        this.metric = metric;
        this.threshold = threshold;
        operator = op;
    }

    public double getThreshold() {
        return threshold;
    }

    public Operator getOperator() {
        return operator;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getMetric() {
        return metric;
    }


    // mine or not
    public boolean match(SensorReading r){
        if (!r.deviceId().equals(deviceId) || !r.metric().equals(metric))
            return false;

        return operator.test(r.value(), threshold);
    }

}
