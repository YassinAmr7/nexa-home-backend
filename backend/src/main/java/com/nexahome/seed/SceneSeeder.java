package com.nexahome.seed;

import com.nexahome.entity.Scene;
import com.nexahome.entity.SceneStep;
import com.nexahome.entity.SceneStep.Action;
import com.nexahome.repository.SceneRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.nexahome.seed.SeedIds.*;

@Component
@Order(3) // after devices and rooms
@ConditionalOnProperty(name = "nexa.seed.enabled", havingValue = "true")
public class SceneSeeder implements CommandLineRunner {
    private final SceneRepository scenes;

    public SceneSeeder(SceneRepository scenes) { this.scenes = scenes; }

    @Override
    public void run(String... args) {
        seed("scene-away", "Away", off(LIVING_CEILING_LIGHT), off(LIVING_FLOOR_LAMP), off(LIVING_TV_PLUG),
                off(LIVING_AC), off(KITCHEN_LIGHT), off(BEDROOM_LAMP), off(BEDROOM_AC));
        seed("scene-movie", "Movie", on(LIVING_TV_PLUG), on(LIVING_CEILING_LIGHT),
                set(LIVING_CEILING_LIGHT, "brightness", "20"), off(LIVING_FLOOR_LAMP));
        seed("scene-morning", "Morning", on(KITCHEN_LIGHT), on(BEDROOM_LAMP),
                set(BEDROOM_LAMP, "brightness", "60"), on(LIVING_AC), set(LIVING_AC, "setpoint", "24"));
    }

    private void seed(String id, String name, SceneStep... steps) {
        if (!scenes.existsById(id)) scenes.save(new Scene(id, HOME, name, List.of(steps)));
    }

    private static SceneStep on(String id) { return new SceneStep(id, Action.ON, null, null); }
    private static SceneStep off(String id) { return new SceneStep(id, Action.OFF, null, null); }
    private static SceneStep set(String id, String key, String value) {
        return new SceneStep(id, Action.SET, key, value);
    }
}
