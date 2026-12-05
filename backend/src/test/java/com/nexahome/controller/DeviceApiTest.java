package com.nexahome.controller;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;

@SpringBootTest
@AutoConfigureMockMvc
class DeviceApiTest extends ApiTestSupport {
    @Test
    void seededDevicesAreListedWithCommonUnits() throws Exception {
        String omar = login("omar@nexa.home");
        mvc.perform(get("/api/v1/homes/home-maadi/devices").header("Authorization", omar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(11)))
                .andExpect(jsonPath("$[?(@.id=='dev-kitchen-fridge')].powerWatts").value(150.0))
                .andExpect(jsonPath("$[?(@.id=='dev-bedroom-ac')].status").value("FAULT"));
    }

    @Test
    void addVoltHomePlugAndLumaXLightBothWorkThroughTheSameInterface() throws Exception {
        String omar = login("omar@nexa.home");
        for (String body : new String[] {
                "{\"vendor\":\"VOLTHOME\",\"kind\":\"POWER\",\"name\":\"Kettle Plug\",\"roomId\":\"room-kitchen\","
                        + "\"params\":{\"loadWatts\":\"2000\"}}",
                "{\"vendor\":\"LUMAX\",\"kind\":\"LIGHT\",\"name\":\"Hall Light\",\"roomId\":\"room-living\"}"}) {
            String created = mvc.perform(post("/api/v1/homes/home-maadi/devices").header("Authorization", omar)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.status").value("OFF"))
                    .andReturn().getResponse().getContentAsString();
            String id = com.jayway.jsonpath.JsonPath.read(created, "$.id");
            mvc.perform(post("/api/v1/devices/" + id + "/on").header("Authorization", omar))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("ONLINE"));
        }
    }

    @Test
    void vendorThatDoesNotMakeAKindIsRejected() throws Exception {
        String omar = login("omar@nexa.home");
        mvc.perform(post("/api/v1/homes/home-maadi/devices").header("Authorization", omar)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vendor\":\"LUMAX\",\"kind\":\"CLIMATE\",\"name\":\"AC\",\"roomId\":\"room-living\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_DEVICE"));
        mvc.perform(get("/api/v1/vendors").header("Authorization", omar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.vendor=='LUMAX')].kinds[?(@.kind=='CLIMATE')].offered").value(false));
    }

    @Test
    void faultyBedroomAcRefusesToTurnOnAndSettingsAreValidated() throws Exception {
        String omar = login("omar@nexa.home");
        mvc.perform(post("/api/v1/devices/dev-bedroom-ac/on").header("Authorization", omar))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DEVICE_UNAVAILABLE"));
        mvc.perform(patch("/api/v1/devices/dev-living-lamp/settings").header("Authorization", omar)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"brightness\":40}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readings.brightness").value(40));
        mvc.perform(patch("/api/v1/devices/dev-living-lamp/settings").header("Authorization", omar)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"brightness\":140}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void outsidersCannotSeeAHousehold() throws Exception {
        String stranger = register("Stranger", "stranger@test.home");
        mvc.perform(get("/api/v1/homes/home-maadi/devices").header("Authorization", stranger))
                .andExpect(status().isForbidden());
    }
}
