package com.nexahome.seed;

import static com.nexahome.seed.SeedIds.*;

import com.nexahome.entity.Floor;
import com.nexahome.entity.Room;
import com.nexahome.repository.FloorRepository;
import com.nexahome.repository.RoomRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2) // after DataSeeder
@ConditionalOnProperty(name = "nexa.seed.enabled", havingValue = "true")
public class TopologySeeder implements CommandLineRunner {
    private final FloorRepository floors;
    private final RoomRepository rooms;

    public TopologySeeder(FloorRepository floors, RoomRepository rooms) {
        this.floors = floors;
        this.rooms = rooms;
    }

    @Override
    public void run(String... args) {
        if (floors.existsById(FLOOR_1)) return;
        floors.save(new Floor(FLOOR_1, HOME, "Floor 1"));
        floors.save(new Floor(FLOOR_2, HOME, "Floor 2"));
        rooms.save(new Room(ROOM_LIVING, FLOOR_1, "Living Room"));
        rooms.save(new Room(ROOM_KITCHEN, FLOOR_1, "Kitchen"));
        rooms.save(new Room(ROOM_BEDROOM, FLOOR_2, "Bedroom"));
    }
}
