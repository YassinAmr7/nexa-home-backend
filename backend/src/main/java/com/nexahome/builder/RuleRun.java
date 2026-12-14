package com.nexahome.builder;

import java.time.Instant;
import java.util.List;

public record RuleRun(String ruleId, String ruleName, String homeId, String cause, List<String> done,
                      List<String> failed, Instant at) {
}
