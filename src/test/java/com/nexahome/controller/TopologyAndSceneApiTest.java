package com.nexahome.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * M3 over HTTP: topology (Composite tree), scenes, area switches, undo/redo and history.
 * Every test builds its own household, so it never depends on (or disturbs) the demo data.
 */
@SpringBootTest
@AutoConfigureMockMvc
class TopologyAndSceneApiTest extends ApiTestSupport {

    // ---------- small helpers ----------

    private String call(MockHttpServletRequestBuilder request, String token, String body, ResultMatcher expected)
            throws Exception {
        request.header("Authorization", token);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(body);
        return mvc.perform(request).andExpect(expected).andReturn().getResponse().getContentAsString();
    }

    private String id(String json) { return JsonPath.read(json, "$.id"); }

    private String newOwner() throws Exception {
        return register("Owner", "owner-" + UUID.randomUUID() + "@test.home");
    }

    private String newHome(String owner) throws Exception {
        return id(call(post("/api/v1/households"), owner, "{\"name\":\"Test Home\"}", status().isCreated()));
    }

    private String floor(String owner, String homeId, String name) throws Exception {
        return id(call(post("/api/v1/homes/" + homeId + "/floors"), owner,
                "{\"name\":\"" + name + "\"}", status().is2xxSuccessful()));
    }

    private String room(String owner, String homeId, String floorId, String name) throws Exception {
        return id(call(post("/api/v1/homes/" + homeId + "/floors/" + floorId + "/rooms"), owner,
                "{\"name\":\"" + name + "\"}", status().is2xxSuccessful()));
    }

    private String light(String owner, String homeId, String roomId, String name) throws Exception {
        return id(call(post("/api/v1/homes/" + homeId + "/devices"), owner,
                "{\"vendor\":\"LUMAX\",\"kind\":\"LIGHT\",\"name\":\"" + name + "\",\"roomId\":\"" + roomId + "\"}",
                status().isCreated()));
    }

    private String plug(String owner, String homeId, String roomId, String name) throws Exception {
        return id(call(post("/api/v1/homes/" + homeId + "/devices"), owner,
                "{\"vendor\":\"VOLTHOME\",\"kind\":\"POWER\",\"name\":\"" + name + "\",\"roomId\":\"" + roomId
                        + "\",\"params\":{\"loadWatts\":\"100\"}}", status().isCreated()));
    }

    private void on(String owner, String deviceId) throws Exception {
        call(post("/api/v1/devices/" + deviceId + "/on"), owner, null, status().isOk());
    }

    private String statusOf(String owner, String deviceId) throws Exception {
        return JsonPath.read(call(get("/api/v1/devices/" + deviceId), owner, null, status().isOk()), "$.status");
    }

    // ---------- Composite tree ----------

    @Test
    void treeShowsTheHierarchyWithPowerAddedUpAtEveryLevel() throws Exception {
        String owner = newOwner();
        String home = newHome(owner);
        String f1 = floor(owner, home, "Ground");
        String living = room(owner, home, f1, "Living");
        String lamp = light(owner, home, living, "Lamp");
        String tv = plug(owner, home, living, "TV");
        on(owner, lamp);
        on(owner, tv);
        call(post("/api/v1/homes/" + home + "/rooms/" + living + "/groups"), owner,
                "{\"name\":\"Media\",\"deviceIds\":[\"" + tv + "\"]}", status().is2xxSuccessful());

        mvcGetTree(owner, home)
                .andExpect(jsonPath("$.type").value("HOME"))
                .andExpect(jsonPath("$.deviceCount").value(2))
                .andExpect(jsonPath("$.powerWatts", greaterThan(100.0)))
                .andExpect(jsonPath("$.children[0].type").value("FLOOR"))
                .andExpect(jsonPath("$.children[0].children[0].type").value("ROOM"))
                .andExpect(jsonPath("$.children[0].children[0].name").value("Living"))
                .andExpect(jsonPath("$..[?(@.type=='GROUP')].name").value("Media"))
                .andExpect(jsonPath("$..[?(@.type=='DEVICE' && @.id=='" + tv + "')].status").value("ONLINE"));
    }

    private ResultActions mvcGetTree(String token, String homeId)
            throws Exception {
        return mvc.perform(get("/api/v1/homes/" + homeId + "/tree").header("Authorization", token))
                .andExpect(status().isOk());
    }

    @Test
    void outsidersCannotSeeTheTree() throws Exception {
        String home = newHome(newOwner());
        String stranger = newOwner();
        call(get("/api/v1/homes/" + home + "/tree"), stranger, null, status().isForbidden());
    }

    // ---------- floors and rooms ----------

    @Test
    void floorsAndRoomsCanBeRenamedAndDeletedButOnlyWhenEmpty() throws Exception {
        String owner = newOwner();
        String home = newHome(owner);
        String f1 = floor(owner, home, "Floor A");
        String r1 = room(owner, home, f1, "Study");
        String lamp = light(owner, home, r1, "Desk Lamp");

        call(patch("/api/v1/homes/" + home + "/floors/" + f1), owner, "{\"name\":\"Ground\"}", status().isOk());
        call(patch("/api/v1/homes/" + home + "/rooms/" + r1), owner, "{\"name\":\"Office\"}", status().isOk());
        call(get("/api/v1/homes/" + home + "/floors"), owner, null, status().isOk());

        call(delete("/api/v1/homes/" + home + "/floors/" + f1), owner, null, status().isConflict());
        String conflict = call(delete("/api/v1/homes/" + home + "/rooms/" + r1), owner, null,
                status().isConflict());
        assertThat((String) JsonPath.read(conflict, "$.code"))
                .isEqualTo("ROOM_NOT_EMPTY");

        call(delete("/api/v1/devices/" + lamp), owner, null, status().isNoContent());
        call(delete("/api/v1/homes/" + home + "/rooms/" + r1), owner, null, status().isNoContent());
        call(delete("/api/v1/homes/" + home + "/floors/" + f1), owner, null, status().isNoContent());
        call(get("/api/v1/homes/" + home + "/floors"), owner, null, status().isOk());
        mvc.perform(get("/api/v1/homes/" + home + "/floors").header("Authorization", owner))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void roomOrFloorOfAnotherHomeIsNotFound() throws Exception {
        String owner = newOwner();
        String home = newHome(owner);
        String otherFloor = floor(owner, newHome(owner), "Other");

        call(post("/api/v1/homes/" + home + "/floors/" + otherFloor + "/rooms"), owner,
                "{\"name\":\"Sneaky\"}", status().isNotFound());
        call(delete("/api/v1/homes/" + home + "/floors/" + otherFloor), owner, null, status().isNotFound());
    }

    // ---------- groups ----------

    @Test
    void groupLifecycleAndCleanupWhenADeviceIsRemoved() throws Exception {
        String owner = newOwner();
        String home = newHome(owner);
        String f1 = floor(owner, home, "Ground");
        String r1 = room(owner, home, f1, "Living");
        String a = light(owner, home, r1, "A");
        String b = light(owner, home, r1, "B");
        String c = light(owner, home, r1, "C");

        String group = id(call(post("/api/v1/homes/" + home + "/rooms/" + r1 + "/groups"), owner,
                "{\"name\":\"Ceiling\",\"deviceIds\":[\"" + a + "\",\"" + b + "\"]}", status().is2xxSuccessful()));

        // a device can only be in one group of the room
        call(post("/api/v1/homes/" + home + "/rooms/" + r1 + "/groups"), owner,
                "{\"name\":\"Clash\",\"deviceIds\":[\"" + a + "\"]}", status().isBadRequest());

        // update keeps its own devices free for itself, and renames
        call(put("/api/v1/homes/" + home + "/groups/" + group), owner,
                "{\"name\":\"All lights\",\"deviceIds\":[\"" + a + "\",\"" + b + "\",\"" + c + "\"]}",
                status().isOk());
        mvc.perform(get("/api/v1/homes/" + home + "/floors").header("Authorization", owner))
                .andExpect(jsonPath("$[0].rooms[0].groups[0].name").value("All lights"))
                .andExpect(jsonPath("$[0].rooms[0].groups[0].deviceIds", hasSize(3)));

        // removing a device takes it out of the group
        call(delete("/api/v1/devices/" + c), owner, null, status().isNoContent());
        mvc.perform(get("/api/v1/homes/" + home + "/floors").header("Authorization", owner))
                .andExpect(jsonPath("$[0].rooms[0].groups[0].deviceIds", hasSize(2)));

        // deleting a group only ungroups: the devices stay
        call(delete("/api/v1/homes/" + home + "/groups/" + group), owner, null, status().isNoContent());
        mvc.perform(get("/api/v1/homes/" + home + "/floors").header("Authorization", owner))
                .andExpect(jsonPath("$[0].rooms[0].groups", hasSize(0)));
        mvc.perform(get("/api/v1/homes/" + home + "/devices").header("Authorization", owner))
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void groupCannotContainADeviceFromAnotherRoom() throws Exception {
        String owner = newOwner();
        String home = newHome(owner);
        String f1 = floor(owner, home, "Ground");
        String r1 = room(owner, home, f1, "Living");
        String r2 = room(owner, home, f1, "Kitchen");
        String kitchenLight = light(owner, home, r2, "Kitchen Light");

        call(post("/api/v1/homes/" + home + "/rooms/" + r1 + "/groups"), owner,
                "{\"name\":\"Wrong\",\"deviceIds\":[\"" + kitchenLight + "\"]}", status().isBadRequest());
    }

    // ---------- scenes, undo, redo, history ----------

    @Test
    void sceneLifecycleWithUndoRedoAndHistory() throws Exception {
        String owner = newOwner();
        String home = newHome(owner);
        String r1 = room(owner, home, floor(owner, home, "Ground"), "Living");
        String lamp = light(owner, home, r1, "Lamp");

        String scene = id(call(post("/api/v1/homes/" + home + "/scenes"), owner,
                "{\"name\":\"Reading\",\"steps\":[{\"deviceId\":\"" + lamp + "\",\"action\":\"ON\"},"
                        + "{\"deviceId\":\"" + lamp + "\",\"action\":\"SET\",\"settingKey\":\"brightness\","
                        + "\"settingValue\":\"40\"}]}", status().isCreated()));

        mvc.perform(get("/api/v1/homes/" + home + "/scenes/" + scene).header("Authorization", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Reading"))
                .andExpect(jsonPath("$.steps", hasSize(2)))
                .andExpect(jsonPath("$.steps[1].settingKey").value("brightness"));

        call(post("/api/v1/homes/" + home + "/scenes/" + scene + "/run"), owner, null, status().isOk());
        assertThat(statusOf(owner, lamp)).isEqualTo("ONLINE");
        mvc.perform(get("/api/v1/devices/" + lamp).header("Authorization", owner))
                .andExpect(jsonPath("$.readings.brightness").value(40));
        mvc.perform(get("/api/v1/homes/" + home + "/history").header("Authorization", owner))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].command").value("Reading"));

        // undo the whole scene as one step
        mvc.perform(post("/api/v1/homes/" + home + "/undo").header("Authorization", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.undone").value(true))
                .andExpect(jsonPath("$.command").value("Reading"));
        assertThat(statusOf(owner, lamp)).isEqualTo("OFF");

        // redo brings it back
        mvc.perform(post("/api/v1/homes/" + home + "/redo").header("Authorization", owner))
                .andExpect(jsonPath("$.undone").value(true))
                .andExpect(jsonPath("$.command").value("Reading"));
        assertThat(statusOf(owner, lamp)).isEqualTo("ONLINE");

        // nothing left to redo
        mvc.perform(post("/api/v1/homes/" + home + "/redo").header("Authorization", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.undone").value(false));

        call(delete("/api/v1/homes/" + home + "/scenes/" + scene), owner, null, status().isNoContent());
        call(get("/api/v1/homes/" + home + "/scenes/" + scene), owner, null, status().isNotFound());
        call(post("/api/v1/homes/" + home + "/scenes/" + scene + "/run"), owner, null, status().isNotFound());
    }

    @Test
    void sceneValidation() throws Exception {
        String owner = newOwner();
        String home = newHome(owner);
        String r1 = room(owner, home, floor(owner, home, "Ground"), "Living");
        String lamp = light(owner, home, r1, "Lamp");

        // SET needs a key and a value
        call(post("/api/v1/homes/" + home + "/scenes"), owner,
                "{\"name\":\"Bad\",\"steps\":[{\"deviceId\":\"" + lamp + "\",\"action\":\"SET\"}]}",
                status().isBadRequest());
        // a scene needs at least one step
        call(post("/api/v1/homes/" + home + "/scenes"), owner, "{\"name\":\"Empty\",\"steps\":[]}",
                status().isBadRequest());
        // a device of another home cannot be used
        String home2 = newHome(owner);
        String foreign = light(owner, home2, room(owner, home2, floor(owner, home2, "F"), "R"), "Foreign");
        call(post("/api/v1/homes/" + home + "/scenes"), owner,
                "{\"name\":\"Steal\",\"steps\":[{\"deviceId\":\"" + foreign + "\",\"action\":\"ON\"}]}",
                status().isBadRequest());
    }

    @Test
    void goodNightTurnsOffLightsAndAirConditionersOnly() throws Exception {
        String owner = newOwner();
        String home = newHome(owner);
        String r1 = room(owner, home, floor(owner, home, "Ground"), "Living");
        String lamp = light(owner, home, r1, "Lamp");
        String tv = plug(owner, home, r1, "TV");
        on(owner, lamp);
        on(owner, tv);

        call(post("/api/v1/homes/" + home + "/scenes/good-night"), owner, null, status().isOk());

        assertThat(statusOf(owner, lamp)).isEqualTo("OFF");
        assertThat(statusOf(owner, tv)).isEqualTo("ONLINE"); // plugs stay on

        mvc.perform(post("/api/v1/homes/" + home + "/undo").header("Authorization", owner))
                .andExpect(jsonPath("$.command").value("Good Night"));
        assertThat(statusOf(owner, lamp)).isEqualTo("ONLINE");
    }

    @Test
    void areaSwitchesWorkOnARoomAndOnTheWholeHome() throws Exception {
        String owner = newOwner();
        String home = newHome(owner);
        String f1 = floor(owner, home, "Ground");
        String r1 = room(owner, home, f1, "Living");
        String r2 = room(owner, home, f1, "Kitchen");
        String a = light(owner, home, r1, "A");
        String b = light(owner, home, r2, "B");

        call(post("/api/v1/homes/" + home + "/areas/" + r1 + "/on"), owner, null, status().isOk());
        assertThat(statusOf(owner, a)).isEqualTo("ONLINE");
        assertThat(statusOf(owner, b)).isEqualTo("OFF"); // other room untouched

        call(post("/api/v1/homes/" + home + "/areas/" + home + "/on"), owner, null, status().isOk());
        assertThat(statusOf(owner, b)).isEqualTo("ONLINE");

        call(post("/api/v1/homes/" + home + "/areas/" + f1 + "/off"), owner, null, status().isOk());
        assertThat(statusOf(owner, a)).isEqualTo("OFF");
        assertThat(statusOf(owner, b)).isEqualTo("OFF");

        call(post("/api/v1/homes/" + home + "/areas/does-not-exist/off"), owner, null, status().isNotFound());
    }

    @Test
    void demoHomeHasItsReadyMadeScenesAndTopology() throws Exception {
        String omar = login("omar@nexa.home");
        mvc.perform(get("/api/v1/homes/home-maadi/scenes").header("Authorization", omar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name=='Movie Night')].steps").value(6))
                .andExpect(jsonPath("$[?(@.name=='Good Morning')].steps").value(4));
        mvc.perform(get("/api/v1/homes/home-maadi/tree").header("Authorization", omar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deviceCount", greaterThan(10)));
    }

    @Test
    void undoWithNothingToUndoIsNotAnError() throws Exception {
        String owner = newOwner();
        String home = newHome(owner);
        mvc.perform(post("/api/v1/homes/" + home + "/undo").header("Authorization", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.undone").value(false));
    }

    // ---------- permissions ----------

    @Test
    void guestsCanLookButNeitherEditTheTopologyNorRunScenes() throws Exception {
        String owner = newOwner();
        String home = newHome(owner);
        String r1 = room(owner, home, floor(owner, home, "Ground"), "Living");
        light(owner, home, r1, "Lamp");

        String guestEmail = "guest-" + UUID.randomUUID() + "@test.home";
        String guest = register("Guest", guestEmail);
        call(post("/api/v1/households/" + home + "/members"), owner,
                "{\"email\":\"" + guestEmail + "\",\"role\":\"GUEST\"}", status().isCreated());

        call(get("/api/v1/homes/" + home + "/tree"), guest, null, status().isOk());
        call(get("/api/v1/homes/" + home + "/floors"), guest, null, status().isOk());
        call(post("/api/v1/homes/" + home + "/floors"), guest, "{\"name\":\"Hacked\"}", status().isForbidden());

        // the new guest has no rooms, so the Proxy refuses the scene
        String denied = call(post("/api/v1/homes/" + home + "/scenes/good-night"), guest, null,
                status().isForbidden());
        assertThat((String) JsonPath.read(denied, "$.code"))
                .isEqualTo("ACCESS_DENIED");
    }
}
