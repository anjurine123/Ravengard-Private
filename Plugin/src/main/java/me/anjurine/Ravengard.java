package me.anjurine;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class Ravengard extends JavaPlugin {

    Listener listener;
    private Hud hud;

    @Override
    public void onEnable() {
        // Plugin startup logic
        hud = new Hud();
        new LunarScoreboard(this).register();
        Bukkit.getPluginManager().registerEvents(listener = new Listener(hud), this);
        Bukkit.getScheduler().runTaskTimer(this, hud::updateAll, 1L, 1L);
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
        if (hud != null) {
            hud.shutdown();
        }
    }
}
