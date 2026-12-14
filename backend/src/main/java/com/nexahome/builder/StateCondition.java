package com.nexahome.builder;

public class Conditions implements ICondition{
    private final String deviceId;
    private final String metric;
    private final Operator operator;
    private final double value;
    
    @Override
    public boolean isMet() {
        return false;
    }
}
