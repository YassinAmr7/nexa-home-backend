package com.nexahome.builder;

public interface RuleAction {
    void execute();

    default String describe() {
        return "run action";
    }
}
