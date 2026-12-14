package com.nexahome.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;

import com.jayway.jsonpath.JsonPath;

import com.nexahome.builder.RuleEngine;
import com.nexahome.energy.EnergyHistory;
import com.nexahome.repository.AlertRepository;
import com.nexahome.repository.DailyEnergyRepository;
import com.nexahome.repository.DeviceRepository;
import com.nexahome.repository.FloorRepository;
import com.nexahome.repository.NotificationRepository;
import com.nexahome.repository.RoomRepository;
import com.nexahome.repository.RuleRepository;
import com.nexahome.repository.SceneRepository;
import com.nexahome.service.DeviceRegistry;

@SpringBootTest
@AutoConfigureMockMvc
class HouseholdAndHistoryApiTest extends ApiTestSupport {
    @Autowired
    private DeviceRegistry devices;
    @Autowired
    private DeviceRepository deviceRows;
    @Autowired
    private FloorRepository floors;
    @Autowired
    private RoomRepository rooms;
    @Autowired
    private SceneRepository scenes;
    @Autowired
    private AlertRepository alerts;
    @Autowired
    private RuleRepository rules;
    @Autowired
    private RuleEngine engine;
    @Autowired
    private NotificationRepository notifications;
    @Autowired
    private DailyEnergyRepository dailyEnergy;
    @Autowired
    private EnergyHistory energyHistory;

    @Test
    void onlyTheOwnerCanRenameAHousehold() throws Exception {
        String owner = register("Rana", "rana@test.home");
        register("Tarek", "tarek@test.home");
        String home = create(owner, "/households", "{\"name\":\"Old Name\"}");
        create(owner, "/households/" + home + "/members", "{\"email\":\"tarek@test.home\",\"role\":\"MEMBER\"}",
                "$.userId");

        mvc.perform(patch("/api/v1/households/" + home).header("Authorization", login("tarek@test.home"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Mine\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/v1/households/" + home).header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/v1/households/" + home).header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"New Name\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberCount").value(2));
        mvc.perform(get("/api/v1/households/" + home).header("Authorization", owner))
                .andExpect(jsonPath("$.name").value("New Name"));
    }

    @Test
    void deletingAHouseholdRemovesEverythingInIt() throws Exception {
        String owner = register("Dina", "dina@test.home");
        register("Samy", "samy@test.home");
        String home = create(owner, "/households", "{\"name\":\"Temp Home\"}");
        create(owner, "/households/" + home + "/members", "{\"email\":\"samy@test.home\",\"role\":\"GUEST\"}",
                "$.userId");
        String floor = create(owner, "/homes/" + home + "/floors", "{\"name\":\"Ground\"}");
        String room = create(owner, "/homes/" + home + "/floors/" + floor + "/rooms", "{\"name\":\"Hall\"}");
        String device = create(owner, "/homes/" + home + "/devices",
                "{\"vendor\":\"LUMAX\",\"kind\":\"LIGHT\",\"name\":\"Hall Light\",\"roomId\":\"" + room + "\"}");
        create(owner, "/homes/" + home + "/rooms/" + room + "/groups",
                "{\"name\":\"Lamps\",\"deviceIds\":[\"" + device + "\"]}");
        create(owner, "/homes/" + home + "/scenes",
                "{\"name\":\"Evening\",\"steps\":[{\"deviceId\":\"" + device + "\",\"action\":\"ON\"}]}");
        String sensor = create(owner, "/homes/" + home + "/devices",
                "{\"vendor\":\"THERMACORE\",\"kind\":\"SENSOR\",\"name\":\"Hall Probe\",\"roomId\":\"" + room + "\"}");
        String rule = create(owner, "/homes/" + home + "/rules",
                "{\"name\":\"Hot hall\",\"trigger\":{\"deviceId\":\"" + sensor + "\",\"metric\":\"temperature\","
                        + "\"operator\":\"GREATER_THAN\",\"threshold\":1000},"
                        + "\"actions\":[{\"type\":\"OFF\",\"deviceId\":\"" + device + "\"}]}");
        energyHistory.record(home, LocalDate.now(), 100, 60);
        devices.require(device).reportFault("test");
        assertThat(engine.getRules()).anyMatch(r -> r.getId().equals(rule));
        assertThat(notifications.findAll()).anyMatch(n -> n.getHomeId().equals(home));

        mvc.perform(delete("/api/v1/households/" + home).header("Authorization", login("samy@test.home")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/households/" + home).header("Authorization", owner))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/households/" + home).header("Authorization", owner))
                .andExpect(status().isNotFound());
        assertThat(devices.find(device)).isEmpty();
        assertThat(deviceRows.existsById(device)).isFalse();
        assertThat(devices.statusHistory(device, 10)).isEmpty();
        assertThat(floors.existsById(floor)).isFalse();
        assertThat(rooms.existsById(room)).isFalse();
        assertThat(scenes.findByHomeId(home)).isEmpty();
        assertThat(alerts.findByHomeIdOrderByCreatedAtDesc(home)).isEmpty();
        assertThat(rules.findByHomeId(home)).isEmpty();
        assertThat(engine.getRules()).noneMatch(r -> r.getId().equals(rule));
        assertThat(notifications.findAll()).noneMatch(n -> n.getHomeId().equals(home));
        assertThat(dailyEnergy.findByHomeIdAndDay(home, LocalDate.now())).isEmpty();
    }

    @Test
    void notFoundMessagesNameWhatIsMissing() throws Exception {
        String omar = login("omar@nexa.home");
        mvc.perform(get("/api/v1/households/no-such-home").header("Authorization", omar))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("no-such-home")));
        mvc.perform(post("/api/v1/households/home-maadi/members").header("Authorization", omar)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ghost@test.home\",\"role\":\"MEMBER\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("ghost@test.home")));
    }

    @Test
    void statusHistoryIsNewestFirstAndIgnoresSettingChanges() throws Exception {
        String omar = login("omar@nexa.home");
        String id = create(omar, "/homes/home-maadi/devices",
                "{\"vendor\":\"LUMAX\",\"kind\":\"LIGHT\",\"name\":\"History Light\",\"roomId\":\"room-living\"}");
        mvc.perform(post("/api/v1/devices/" + id + "/on").header("Authorization", omar)).andExpect(status().isOk());
        mvc.perform(patch("/api/v1/devices/" + id + "/settings").header("Authorization", omar)
                .contentType(MediaType.APPLICATION_JSON).content("{\"brightness\":50}")).andExpect(status().isOk());
        devices.require(id).reportFault("flicker");

        mvc.perform(get("/api/v1/devices/" + id + "/history").header("Authorization", omar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].status").value("FAULT"))
                .andExpect(jsonPath("$[0].message").value("needs attention: flicker"))
                .andExpect(jsonPath("$[1].status").value("ONLINE"))
                .andExpect(jsonPath("$[2].status").value("OFF"));
        mvc.perform(get("/api/v1/devices/" + id + "/history?limit=1").header("Authorization", omar))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/v1/devices/" + id + "/history?limit=0").header("Authorization", omar))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/devices/" + id + "/history").header("Authorization",
                        register("Outsider", "outsider@test.home")))
                .andExpect(status().isForbidden());
    }

    @Test
    void unknownUrlIs404AndWrongMethodIs405() throws Exception {
        String omar = login("omar@nexa.home");
        mvc.perform(get("/api/v1/nope").header("Authorization", omar))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(delete("/api/v1/vendors").header("Authorization", omar))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    private String create(String auth, String url, String body) throws Exception {
        return create(auth, url, body, "$.id");
    }

    private String create(String auth, String url, String body, String idPath) throws Exception {
        String response = mvc.perform(post("/api/v1" + url).header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, idPath);
    }
}
