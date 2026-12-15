package com.nexahome.seed;

import static com.nexahome.seed.SeedIds.*;

import com.nexahome.entity.Scene;
import com.nexahome.entity.SceneStep;
import com.nexahome.entity.SceneStep.Action;
import com.nexahome.repository.SceneRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Two ready-made scenes for the demo. Good Night needs no seed: it is built from the home tree. */
@Component
@Order(3) // after DataSeeder (devices) and TopologySeeder (rooms)
@ConditionalOnProperty(name = "nexa.seed.enabled", havingValue = "true")
public class SceneSeeder implements CommandLineRunner {
    private final SceneRepository scenes;

    public SceneSeeder(SceneRepository scenes) { this.scenes = scenes; }

    @Override
    public void run(String... args) {
        if (!scenes.findByHomeId(HOME).isEmpty()) return;
        scenes.save(new Scene(SCENE_MOVIE_NIGHT, HOME, "Movie Night", List.of(
                new SceneStep(KITCHEN_LIGHT, Action.OFF, null, null),
                new SceneStep(LIVING_CEILING_LIGHT, Action.ON, null, null),
                new SceneStep(LIVING_CEILING_LIGHT, Action.SET, "brightness", "20"),
                new SceneStep(LIVING_FLOOR_LAMP, Action.ON, null, null),
                new SceneStep(LIVING_FLOOR_LAMP, Action.SET, "brightness", "30"),
                new SceneStep(LIVING_TV_PLUG, Action.ON, null, null))));
        scenes.save(new Scene(SCENE_GOOD_MORNING, HOME, "Good Morning", List.of(
                new SceneStep(KITCHEN_LIGHT, Action.ON, null, null),
                new SceneStep(LIVING_CEILING_LIGHT, Action.ON, null, null),
                new SceneStep(LIVING_CEILING_LIGHT, Action.SET, "brightness", "100"),
                new SceneStep(LIVING_AC, Action.ON, null, null))));
    }
}
