package me.anjurine.ravengard;

import me.anjurine.ravengard.management.item.LockedSlots;
import me.anjurine.ravengard.management.item.kits.StarterKit;
import me.anjurine.ravengard.management.Cooldown;
import me.anjurine.ravengard.management.Hud;
import me.anjurine.ravengard.util.LunarScoreboard;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Files;

public final class Ravengard extends JavaPlugin {
    private Listener listener;
    private Cooldown cooldown;
    private Hud hud;

    @Override
    public void onEnable() {
        var items = getDataFolder().toPath().resolve("items.json");
        if (Files.notExists(items)) saveResource("items.json", false);
        StarterKit.load(items);

        hud = new Hud();
        cooldown = new Cooldown(this);
        new LunarScoreboard(this).register();
        listener = new Listener(hud, cooldown);
        Bukkit.getPluginManager().registerEvents(listener, this);
        Bukkit.getPluginManager().registerEvents(new LockedSlots(), this);
    }

    @Override
    public void onDisable() {
        if (listener != null) {
            listener.shutdown();
        }
        if (hud != null) {
            hud.shutdown();
        }
    }
}
