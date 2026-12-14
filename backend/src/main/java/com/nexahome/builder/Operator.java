package com.nexahome.builder;

public enum Operator {
    GREATER_THAN, LESS_THAN, EQUALS;

    public boolean test(double actual, double expected) {
        return switch (this) {
            case GREATER_THAN -> actual > expected;
            case LESS_THAN    -> actual < expected;
            case EQUALS       -> actual == expected;
        };
    }
}
