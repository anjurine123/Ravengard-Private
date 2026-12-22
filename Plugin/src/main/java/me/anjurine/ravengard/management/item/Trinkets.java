package me.anjurine.ravengard.management.item;

import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import io.papermc.paper.datacomponent.DataComponentTypes;
import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.prop.Trinket;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldUnloadEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public final class Trinkets implements Listener {
    private record Config(List<String> pool, List<Spot> spots) {}
    private record Spot(String world, Integer x, Integer y, Integer z, float yaw) {}

    private final Path file;
    private final EntityManager entities;
    private final Map<Spot, String> rolls = new HashMap<>();
    private final Set<Spot> collected = new HashSet<>();
    private final Map<Spot, Trinket> spawned = new HashMap<>();
    private Config config;

    public Trinkets(Path file, EntityManager entities) {
        this.file = file;
        this.entities = entities;
    }

    public void load() {
        Config next = read();
        clear();
        config = next;
        collected.retainAll(config.spots);
        rolls.entrySet().removeIf(entry -> !config.spots.contains(entry.getKey()) || !config.pool.contains(entry.getValue()));
        update();
    }

    public void clear() {
        config = null;
        spawned.values().forEach(entities::unregister);
        spawned.clear();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onUnload(WorldUnloadEvent event) {
        String name = event.getWorld().getName();
        rolls.keySet().removeIf(spot -> spot.world.equals(name));
        collected.removeIf(spot -> spot.world.equals(name));
        spawned.keySet().removeIf(spot -> spot.world.equals(name));
    }

    @EventHandler
    public void onTick(ServerTickEndEvent event) {
        final int updateTicks = 5;
        if (event.getTickNumber() % updateTicks == 0) update();
    }

    private void update() {
        if (config == null) return;
        spawned.values().removeIf(prop -> !prop.isAlive());
        for (Spot spot : config.spots) {
            if (collected.contains(spot) || spawned.containsKey(spot)) continue;
            World world = Bukkit.getWorld(spot.world);
            if (world == null) continue;
            // Roll once per world, independently of chunk visibility.
            String id = rolls.computeIfAbsent(spot, ignored ->
                    config.pool.get(ThreadLocalRandom.current().nextInt(config.pool.size())));
            int chunkX = spot.x >> 4, chunkZ = spot.z >> 4;
            if (!world.isChunkLoaded(chunkX, chunkZ) || !world.getChunkAt(chunkX, chunkZ).isEntitiesLoaded()) continue;

            Location center = new Location(world, spot.x + 0.5, spot.y + 0.5, spot.z + 0.5, spot.yaw, 0);
            String model = ItemRegistry.get(id).getData(DataComponentTypes.ITEM_MODEL).value();
            Trinket prop = new Trinket(entities, center, model, id, () -> collected.add(spot));
            spawned.put(spot, entities.register(prop));
        }
    }

    private Config read() {
        Config next;
        try (var reader = Files.newBufferedReader(file)) {
            next = new GsonBuilder().setStrictness(Strictness.STRICT).create().fromJson(reader, Config.class);
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Cannot read " + file, e);
        }
        if (next == null || next.pool == null || next.pool.isEmpty() || next.spots == null) {
            throw new IllegalArgumentException(file + ": expected nonempty pool and spots");
        }
        for (String id : next.pool) {
            Key model = ItemRegistry.get(id).getData(DataComponentTypes.ITEM_MODEL);
            if (model == null || !model.namespace().equals(ItemDefinition.PACK)
                    || !model.value().startsWith("item/gameplay/trinkets/")) {
                throw new IllegalArgumentException(file + ": invalid trinket " + id);
            }
        }
        Set<String> positions = new HashSet<>();
        for (Spot spot : next.spots) {
            if (spot == null || spot.world == null || spot.world.isBlank() || spot.x == null || spot.y == null
                    || spot.z == null || !positions.add(spot.world + ":" + spot.x + ":" + spot.y + ":" + spot.z)) {
                throw new IllegalArgumentException(file + ": invalid or duplicate spot " + spot);
            }
        }
        return next;
    }
}
