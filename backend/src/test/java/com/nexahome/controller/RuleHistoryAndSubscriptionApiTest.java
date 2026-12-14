package com.nexahome.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

import com.nexahome.builder.RuleEngine;
import com.nexahome.dto.SensorReading;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.observer.SensorHub;
import com.nexahome.observer.UserSubscriptionObserver;
import com.nexahome.repository.ReadingSubscriptionRepository;
import com.nexahome.service.DeviceRegistry;
import com.nexahome.service.HouseholdService;
import com.nexahome.service.LiveFeedPublisher;
import com.nexahome.service.RuleService;

@SpringBootTest
@AutoConfigureMockMvc
class RuleHistoryAndSubscriptionApiTest extends ApiTestSupport {
    private static final String HOME = "/homes/home-maadi";

    @Autowired
    private RuleEngine engine;
    @Autowired
    private RuleService ruleService;
    @Autowired
    private DeviceRegistry devices;
    @Autowired
    private ReadingSubscriptionRepository subscriptions;
    @Autowired
    private HouseholdService households;

    @Test
    void scheduledRuleIsSavedReloadedAndRecordedInTheHistory() throws Exception {
        String omar = login("omar@nexa.home");
        String lamp = lamp(omar, "Schedule Lamp");
        String rule = create(omar, HOME + "/rules", "{\"name\":\"Evening lamp\","
                + "\"trigger\":{\"type\":\"TIME\",\"time\":\"03:07\",\"days\":[\"MONDAY\",\"TUESDAY\"]},"
                + "\"actions\":[{\"type\":\"ON\",\"deviceId\":\"" + lamp + "\"}]}");
        mvc.perform(get("/api/v1" + HOME + "/rules").header("Authorization", omar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id=='" + rule + "')].trigger.time").value("03:07"));

        engine.removeRule(rule);
        ruleService.loadSavedRules();
        engine.onTime(LocalDateTime.of(2026, 12, 16, 3, 7)); // Wednesday
        assertThat(devices.require(lamp).getStatus()).isEqualTo(DeviceStatus.OFF);
        engine.onTime(LocalDateTime.of(2026, 12, 14, 3, 7)); // Monday
        assertThat(devices.require(lamp).getStatus()).isEqualTo(DeviceStatus.ONLINE);

        mvc.perform(get("/api/v1/rules/" + rule + "/history").header("Authorization", omar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].result").value("SUCCESS"))
                .andExpect(jsonPath("$[0].details").value("turn on Schedule Lamp"))
                .andExpect(jsonPath("$[0].cause").value("scheduled for 03:07"));
    }

    @Test
    void forcedReadingFiresARuleAndAFailedActionIsRecorded() throws Exception {
        String omar = login("omar@nexa.home");
        String lamp = lamp(omar, "Broken Lamp");
        devices.require(lamp).reportFault("burnt out");
        String rule = create(omar, HOME + "/rules", "{\"name\":\"Very hot\",\"trigger\":{\"deviceId\":\"dev-bedroom-env\","
                + "\"metric\":\"temperature\",\"operator\":\"GREATER_THAN\",\"threshold\":45},"
                + "\"actions\":[{\"type\":\"ON\",\"deviceId\":\"" + lamp + "\"}]}");

        simulate(omar, "dev-bedroom-env", "temperature", 50).andExpect(status().isOk())
                .andExpect(jsonPath("$.readings.temperature").value(50.0));
        simulate(omar, "dev-bedroom-env", "temperature", 22).andExpect(status().isOk());

        mvc.perform(get("/api/v1" + HOME + "/rule-history").header("Authorization", omar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.ruleId=='" + rule + "')].result").value("FAILED"));
        simulate(omar, "dev-bedroom-env", "temperature", 500).andExpect(status().isBadRequest());
        simulate(omar, "dev-bedroom-env", "colour", 1).andExpect(status().isBadRequest());
        simulate(login("cleaner@nexa.home"), "dev-bedroom-env", "temperature", 30).andExpect(status().isForbidden());
    }

    @Test
    void deviceEventRuleReactsToAnotherDevice() throws Exception {
        String omar = login("omar@nexa.home");
        String first = lamp(omar, "First Lamp");
        String second = lamp(omar, "Second Lamp");
        create(omar, HOME + "/rules", "{\"name\":\"Follow\",\"trigger\":{\"type\":\"DEVICE_EVENT\",\"deviceId\":\""
                + first + "\",\"status\":\"ONLINE\"},\"actions\":[{\"type\":\"ON\",\"deviceId\":\"" + second + "\"}]}");

        mvc.perform(post("/api/v1/devices/" + first + "/on").header("Authorization", omar)).andExpect(status().isOk());

        for (int i = 0; i < 50 && devices.require(second).getStatus() != DeviceStatus.ONLINE; i++) {
            Thread.sleep(100);
        }
        assertThat(devices.require(second).getStatus()).isEqualTo(DeviceStatus.ONLINE);
    }

    @Test
    void invalidTriggersAreRejected() throws Exception {
        String omar = login("omar@nexa.home");
        for (String trigger : List.of("{\"type\":\"TIME\",\"time\":\"25:99\"}", "{\"type\":\"TIME\"}",
                "{\"type\":\"DEVICE_EVENT\",\"deviceId\":\"dev-living-tv\"}", "{\"deviceId\":\"dev-living-temp\"}")) {
            mvc.perform(post("/api/v1" + HOME + "/rules").header("Authorization", omar)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Bad\",\"trigger\":" + trigger
                                    + ",\"actions\":[{\"type\":\"ON\",\"deviceId\":\"dev-living-tv\"}]}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void usersOnlyGetTheReadingsTheySubscribedTo() throws Exception {
        String mona = login("mona@nexa.home");
        String id = create(mona, "/subscriptions", "{\"deviceId\":\"dev-living-temp\",\"metric\":\"temperature\"}");
        mvc.perform(post("/api/v1/subscriptions").header("Authorization", mona).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deviceId\":\"dev-living-temp\",\"metric\":\"temperature\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/subscriptions").header("Authorization", register("Nosy", "nosy@test.home"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"deviceId\":\"dev-living-temp\"}"))
                .andExpect(status().isForbidden());

        List<String> sent = new ArrayList<>();
        LiveFeedPublisher feed = new LiveFeedPublisher(null) {
            @Override
            public void publishToUser(String userId, Object payload) {
                sent.add(userId);
            }
        };
        SensorHub hub = new SensorHub();
        new UserSubscriptionObserver(subscriptions, households, feed, hub);
        hub.notifyObservers(reading("dev-living-temp", "temperature"));
        hub.notifyObservers(reading("dev-living-temp", "humidity"));
        hub.notifyObservers(reading("dev-bedroom-env", "temperature"));
        assertThat(sent).containsExactly("user-mona");

        mvc.perform(delete("/api/v1/subscriptions/" + id).header("Authorization", login("omar@nexa.home")))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/subscriptions/" + id).header("Authorization", mona))
                .andExpect(status().isNoContent());
        hub.notifyObservers(reading("dev-living-temp", "temperature"));
        assertThat(sent).hasSize(1);
    }

    private static SensorReading reading(String deviceId, String metric) {
        return new SensorReading("home-maadi", deviceId, "room", metric, 25, "C", Instant.now());
    }

    private ResultActions simulate(String auth, String deviceId, String metric,
                                   double value) throws Exception {
        return mvc.perform(post("/api/v1/devices/" + deviceId + "/readings").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"metric\":\"" + metric + "\",\"value\":" + value + "}"));
    }

    private String lamp(String auth, String name) throws Exception {
        return create(auth, HOME + "/devices", "{\"vendor\":\"LUMAX\",\"kind\":\"LIGHT\",\"name\":\"" + name
                + "\",\"roomId\":\"room-living\"}");
    }

    private String create(String auth, String url, String body) throws Exception {
        String response = mvc.perform(post("/api/v1" + url).header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }
}
