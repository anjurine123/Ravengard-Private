package me.anjurine.ravengard;

import me.anjurine.ravengard.management.Hud;
import me.anjurine.ravengard.util.LunarScoreboard;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class Ravengard extends JavaPlugin {

    private Listener listener;
    private Hud hud;

    @Override
    public void onEnable() {
        hud = new Hud();
        new LunarScoreboard(this).register();
        listener = new Listener(hud);
        Bukkit.getPluginManager().registerEvents(listener, this);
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
