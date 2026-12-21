package me.anjurine;

import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public class Listener implements org.bukkit.event.Listener {
    private int currentHealth = 91;
    private int maxHealth = 200;
    private int currentStamnia = 100;
    private int maxStamnia = 78;

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        teleport(player, 5, 66, 0);
        look(player, 90, 0);
    }

    @EventHandler
    public void onTp(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        player.getAttribute(Attribute.MAX_HEALTH).setBaseValue(40);
        player.setHealth(40);
        player.setFoodLevel(20);
        player.setSaturation(20);
        player.setExp(1.0f);
        player.setLevel(0);
    }

    private void teleport(Player player, int x, int y, int z) {
        player.teleport(new Location(player.getWorld(), x, y, z));
    }

    private void look(Player player, int yaw, int pitch) {
        player.setRotation(yaw, pitch);
    }
}
