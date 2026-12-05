package com.nexahome.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
class AuthAndHouseholdApiTest extends ApiTestSupport {
    @Test
    void seededOwnerCanLogInAndSeesTheDemoHousehold() throws Exception {
        String omar = login("omar@nexa.home");
        mvc.perform(get("/api/v1/auth/me").header("Authorization", omar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.name").value("Omar"))
                .andExpect(jsonPath("$.households[0].id").value("home-maadi"))
                .andExpect(jsonPath("$.households[0].myRole").value("OWNER"));
    }

    @Test
    void wrongPasswordAndMissingTokenAreRejected() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"omar@nexa.home\",\"password\":\"nope\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("BAD_CREDENTIALS"));
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void duplicateEmailAndInvalidBodyGiveTheSharedErrorShape() throws Exception {
        register("Dup", "dup@test.home");
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Dup\",\"email\":\"dup@test.home\",\"password\":\"password123\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"not-an-email\",\"password\":\"1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details.email").exists());
    }

    @Test
    void ownerCreatesHomeInvitesChangesRoleAndSetsGuestPermissions() throws Exception {
        String owner = register("Hana", "hana@test.home");
        register("Karim", "karim@test.home");
        String karimLogin = login("karim@test.home");

        String home = mvc.perform(post("/api/v1/households").header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Zamalek Flat\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.myRole").value("OWNER"))
                .andReturn().getResponse().getContentAsString();
        String homeId = JsonPath.read(home, "$.id");

        String member = mvc.perform(post("/api/v1/households/" + homeId + "/members").header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"karim@test.home\",\"role\":\"MEMBER\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String karimId = JsonPath.read(member, "$.userId");

        mvc.perform(patch("/api/v1/households/" + homeId + "/members/" + karimId + "/role")
                        .header("Authorization", karimLogin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"OWNER\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(patch("/api/v1/households/" + homeId + "/members/" + karimId + "/role")
                        .header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"GUEST\"}"))
                .andExpect(status().isOk());
        mvc.perform(put("/api/v1/households/" + homeId + "/members/" + karimId + "/permissions")
                        .header("Authorization", owner).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomIds\":[\"room-a\"],\"deviceIds\":[],\"days\":[\"SATURDAY\"],"
                                + "\"from\":\"10:00\",\"to\":\"14:00\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/households/" + homeId).header("Authorization", karimLogin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.myRole").value("GUEST"))
                .andExpect(jsonPath("$.members[?(@.userId=='" + karimId + "')].permissions.from").value("10:00"));
    }

    @Test
    void lastOwnerCannotBeDemoted() throws Exception {
        String owner = register("Solo", "solo@test.home");
        String me = mvc.perform(get("/api/v1/auth/me").header("Authorization", owner))
                .andReturn().getResponse().getContentAsString();
        String myId = JsonPath.read(me, "$.user.id");
        String home = mvc.perform(post("/api/v1/households").header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Solo Home\"}"))
                .andReturn().getResponse().getContentAsString();

        mvc.perform(patch("/api/v1/households/" + JsonPath.read(home, "$.id") + "/members/" + myId + "/role")
                        .header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"MEMBER\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("LAST_OWNER"));
    }
}
