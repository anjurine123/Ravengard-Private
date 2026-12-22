package me.anjurine.ravengard.entity.prop.door;

import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.prop.door.DoorRooms.Placement;
import me.anjurine.ravengard.entity.prop.door.DoorRooms.Room;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class DoorConfig {
    private record Config(List<Room> rooms, List<DoorEntry> doors) {}

    private record DoorEntry(String model, String world, Integer x, Integer y, Integer z, Float yaw) {}

    private final Path file;
    private final EntityManager entities;
    private final Map<Placement, Door> spawned = new HashMap<>();
    private final Set<Placement> open = new HashSet<>();
    private DoorRooms rooms;

    public DoorConfig(Path file, EntityManager entities) {
        this.file = file;
        this.entities = entities;
    }

    public int load() {
        DoorRooms layout = read();
        clear();
        rooms = layout;
        update();
        return rooms.doors().size();
    }

    public void clear() {
        spawned.values().forEach(entities::unregister);
        spawned.clear();
        open.clear();
        rooms = null;
    }

    public void ensureWorld(World world) {
        try {
            rooms = read();
            open.retainAll(rooms.doors());
            update();
        } catch (RuntimeException e) {
            Bukkit.getLogger().warning("Cannot reload doors for " + world.getName() + ": " + e.getMessage());
        }
    }

    public void update() {
        if (rooms == null) return;
        var wanted = new LinkedHashSet<Placement>();
        for (Player player : Bukkit.getOnlinePlayers()) wanted.addAll(rooms.nearby(player.getLocation()));
        sync(wanted);
    }

    private void sync(Set<Placement> wanted) {
        spawned.entrySet().removeIf(entry -> {
            Placement placement = entry.getKey();
            Door door = entry.getValue();
            if (door.isAlive() && wanted.remove(placement)) return false;
            if (door.isOpen() && rooms.doors().contains(placement)) open.add(placement);
            else open.remove(placement);
            entities.unregister(door);
            return true;
        });
        for (Placement placement : wanted) {
            World world = Bukkit.getWorld(placement.world());
            if (world == null) continue;
            Location block = new Location(world, placement.x(), placement.y(), placement.z());
            Door door = Door.at(entities, placement.model(), block, placement.yaw(), open.contains(placement));
            if (door.chunksReady()) spawned.put(placement, entities.register(door));
        }
    }

    private DoorRooms read() {
        Config config;
        try (var reader = Files.newBufferedReader(file)) {
            config = new GsonBuilder().setStrictness(Strictness.STRICT).create().fromJson(reader, Config.class);
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Cannot read " + file, e);
        }
        if (config == null || config.doors == null) {
            throw new IllegalArgumentException(file + ": missing doors");
        }
        if (config.rooms == null) throw new IllegalArgumentException(file + ": missing rooms");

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
        return new DoorRooms(config.rooms, placements);
    }
}
