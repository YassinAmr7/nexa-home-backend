package com.nexahome.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;

import com.jayway.jsonpath.JsonPath;

import com.nexahome.builder.RuleEngine;
import com.nexahome.service.RuleService;

@SpringBootTest
@AutoConfigureMockMvc
class RuleApiTest extends ApiTestSupport {
    @Autowired
    private RuleService ruleService;
    @Autowired
    private RuleEngine engine;

    @Test
    void ruleWithAConditionCanBeListedDisabledAndReloaded() throws Exception {
        String omar = login("omar@nexa.home");
        String created = mvc.perform(post("/api/v1/homes/home-maadi/rules").header("Authorization", omar)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Condition rule\","
                                + "\"trigger\":{\"deviceId\":\"dev-living-temp\",\"metric\":\"temperature\","
                                + "\"operator\":\"GREATER_THAN\",\"threshold\":1000},"
                                + "\"conditions\":[{\"type\":\"TOTAL_POWER\",\"operator\":\"GREATER_THAN\",\"value\":100}],"
                                + "\"actions\":[{\"type\":\"OFF\",\"deviceId\":\"dev-living-tv\"}]}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(created, "$.id");

        mvc.perform(get("/api/v1/homes/home-maadi/rules").header("Authorization", omar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id=='" + id + "')].conditions[0].value").value(100.0));
        mvc.perform(patch("/api/v1/rules/" + id + "/enabled?enabled=false").header("Authorization", omar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        // same as restarting the app: forget the rule, then load it from the database
        engine.removeRule(id);
        ruleService.loadSavedRules();
        assertThat(engine.getRules()).anySatisfy(rule -> {
            assertThat(rule.getId()).isEqualTo(id);
            assertThat(rule.isEnabled()).isFalse();
            assertThat(rule.getConditions()).hasSize(1);
        });

        mvc.perform(delete("/api/v1/rules/" + id).header("Authorization", omar))
                .andExpect(status().isNoContent());
    }
}
