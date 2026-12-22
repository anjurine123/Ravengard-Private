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
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public final class DoorConfig {
    private record Config(List<DoorEntry> doors) {}

    private record DoorEntry(String model, String world, Integer x, Integer y, Integer z, Float yaw) {}

    private record Placement(DoorModel model, String world, int x, int y, int z, float yaw) {}

    private final Path file;
    private final EntityManager entities;
    private final Map<Placement, Door> spawned = new HashMap<>();

    public DoorConfig(Path file, EntityManager entities) {
        this.file = file;
        this.entities = entities;
    }

    public int load() {
        List<Placement> placements = read();
        spawned.values().forEach(entities::unregister);
        spawned.clear();
        for (World world : Bukkit.getWorlds()) sync(world, placements);
        return spawned.size();
    }

    public void ensureWorld(World world) {
        try {
            sync(world, read());
        } catch (RuntimeException e) {
            Bukkit.getLogger().warning("Cannot reload doors for " + world.getName() + ": " + e.getMessage());
        }
    }

    private void sync(World world, List<Placement> placements) {
        var wanted = new LinkedHashSet<Placement>();
        for (Placement placement : placements) {
            if (Bukkit.getWorld(placement.world) == world) wanted.add(placement);
        }
        spawned.entrySet().removeIf(entry -> {
            Door door = entry.getValue();
            if (!door.isAlive()) return true;
            if (door.world() != world || wanted.remove(entry.getKey())) return false;
            entities.unregister(door);
            return true;
        });
        for (Placement placement : wanted) {
            Location block = new Location(world, placement.x, placement.y, placement.z);
            spawned.put(placement, Door.place(entities, placement.model, block, placement.yaw));
        }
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
