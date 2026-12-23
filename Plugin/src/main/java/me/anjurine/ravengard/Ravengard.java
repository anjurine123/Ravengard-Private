package me.anjurine.ravengard;

import me.anjurine.ravengard.command.RavengardCommand;
import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.animation.AnimationRegistry;
import me.anjurine.ravengard.entity.model.ModelRegistry;
import me.anjurine.ravengard.management.item.Trinkets;
import me.anjurine.ravengard.entity.prop.door.DoorConfig;
import me.anjurine.ravengard.management.item.LockedSlots;
import me.anjurine.ravengard.management.item.kits.StarterKit;
import me.anjurine.ravengard.management.Cooldown;
import me.anjurine.ravengard.management.Hud;
import me.anjurine.ravengard.util.LunarScoreboard;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Files;
import java.nio.file.Path;

public final class Ravengard extends JavaPlugin {
    private Listener listener;
    private Cooldown cooldown;
    private Hud hud;
    private EntityManager entities;
    private DoorConfig doors;

    @Override
    public void onEnable() {
        Path items = getDataFolder().toPath().resolve("items.json");
        saveResource("items.json", true);
        StarterKit.load(items);

        hud = new Hud();
        cooldown = new Cooldown(this);
        new LunarScoreboard(this).register();
        entities = new EntityManager();
        Bukkit.getPluginManager().registerEvents(entities, this);
        saveResource("trinkets.json", true);
        Path trinketFile = getDataFolder().toPath().resolve("trinkets.json");
        Trinkets trinkets = new Trinkets(trinketFile, entities);
        Bukkit.getPluginManager().registerEvents(trinkets, this);
        trinkets.load();
        saveResource("doors.json", true);
        doors = new DoorConfig(getDataFolder().toPath().resolve("doors.json"), entities);
        getLogger().info("Configured " + doors.load() + " doors");
        saveResource("animations/training_dummy_hit.json", true);
        saveResource("animations/commander_idle.json", true);
        saveResource("animations/commander_saying.json", true);
        saveResource("animations/zombie_knight_walk.json", true);
        saveResource("animations/zombie_knight_attack.json", true);
        saveResource("animations/zombie_knight_attack_heavy.json", true);
        Path animations = getDataFolder().toPath().resolve("animations");
        AnimationRegistry.load(animations);
        saveResource("models/training_dummy.json", true);
        saveResource("models/commander.json", true);
        saveResource("models/zombie_knight.json", true);
        Path models = getDataFolder().toPath().resolve("models");
        ModelRegistry.load(models);

        listener = new Listener(hud, cooldown, doors);
        Bukkit.getPluginManager().registerEvents(listener, this);
        Bukkit.getPluginManager().registerEvents(new LockedSlots(), this);

        var command = getCommand("ravengard");
        if (command != null) command.setExecutor(new RavengardCommand(entities, doors, trinkets, animations, models));
    }

    @Override
    public void onDisable() {
        if (entities != null) {
            entities.clear();
        }
        if (listener != null) {
            listener.shutdown();
        }
        if (hud != null) {
            hud.shutdown();
        }
    }
}
