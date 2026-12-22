package me.anjurine.ravengard.entity.prop.door;

import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import me.anjurine.ravengard.entity.EntityManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class DoorConfig {
    private record Config(List<DoorEntry> doors) {}

    private record DoorEntry(String model, String world, Integer x, Integer y, Integer z, Float yaw) {}

    private record Placement(DoorModel model, String world, int x, int y, int z, float yaw) {}

    private final Path file;
    private final EntityManager entities;
    private final List<Door> spawned = new ArrayList<>();

    public DoorConfig(Path file, EntityManager entities) {
        this.file = file;
        this.entities = entities;
    }

    public int load() {
        List<Placement> placements = read();
        for (Door door : spawned) {
            entities.unregister(door);
        }
        spawned.clear();
        for (Placement placement : placements) {
            World world = Bukkit.getWorld(placement.world);
            if (world == null) continue;
            Location block = new Location(world, placement.x, placement.y, placement.z);
            spawned.add(Door.place(entities, placement.model, block, placement.yaw));
        }
        return spawned.size();
    }

    private List<Placement> read() {
        Config config;
        try (var reader = Files.newBufferedReader(file)) {
            config = new GsonBuilder().setStrictness(Strictness.STRICT).create().fromJson(reader, Config.class);
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Cannot read " + file, e);
        }
        if (config == null || config.doors == null) {
            throw new IllegalArgumentException(file + ": missing doors");
        }

        List<Placement> placements = new ArrayList<>();
        for (int i = 0; i < config.doors.size(); i++) {
            DoorEntry entry = config.doors.get(i);
            String label = file + " [doors[" + i + "]]";
            if (entry == null) throw new IllegalArgumentException(label + ": empty entry");
            if (entry.model == null || entry.model.isBlank()) {
                throw new IllegalArgumentException(label + ": missing model");
            }
            if (entry.world == null || entry.world.isBlank()) {
                throw new IllegalArgumentException(label + ": missing world");
            }
            if (entry.x == null || entry.y == null || entry.z == null) {
                throw new IllegalArgumentException(label + ": missing position");
            }
            DoorModel model;
            try {
                model = DoorModel.byId(entry.model);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(label + ": " + e.getMessage(), e);
            }
            float yaw = entry.yaw == null ? 0f : entry.yaw;
            placements.add(new Placement(model, entry.world, entry.x, entry.y, entry.z, yaw));
        }
        return placements;
    }
}
