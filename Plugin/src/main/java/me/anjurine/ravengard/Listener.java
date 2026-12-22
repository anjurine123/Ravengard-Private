package me.anjurine.ravengard;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import me.anjurine.ravengard.management.Hud;
import me.anjurine.ravengard.management.status.Health;
import me.anjurine.ravengard.management.status.Stamina;
import net.kyori.adventure.util.Ticks;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSprintEvent;

import java.util.HashMap;
import java.util.Map;

public class Listener implements org.bukkit.event.Listener {
    private final Hud hud;
    private final Map<Player, Stamina> staminaByPlayer = new HashMap<>();

    public Listener(Hud hud) {
        this.hud = hud;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        teleport(player, 5, 66, 0);
        look(player, 90, 0);
        hud.update(player, Stamina.StaminaBar.read(player));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        staminaByPlayer.remove(event.getPlayer());
        hud.remove(event.getPlayer());
    }

    @EventHandler
    public void onTick(ServerTickEndEvent event) {
        boolean regenHealth = event.getTickNumber() % Ticks.TICKS_PER_SECOND == 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (regenHealth) {
                Health.regenerate(player);
            }
            Stamina.StaminaBar bar = stamina(player).tick();
            hud.update(player, bar);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onRegainHealth(EntityRegainHealthEvent event) {
        RegainReason reason = event.getRegainReason();
        if (event.getEntity() instanceof Player && (reason == RegainReason.REGEN || reason == RegainReason.SATIATED)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onSprint(PlayerToggleSprintEvent event) {
        Player player = event.getPlayer();
        if (event.isSprinting() && !stamina(player).canSprint()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onRespawn(PlayerPostRespawnEvent event) {
        stamina(event.getPlayer()).refill();
    }

    @EventHandler
    public void onTp(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        player.getAttribute(Attribute.MAX_HEALTH).setBaseValue(40);
        player.setHealth(40);
        player.setFoodLevel(20);
        player.setSaturation(20);
        stamina(player).refill();
        player.setLevel(0);
        hud.update(player, Stamina.StaminaBar.read(player));
    }

    void shutdown() {
        staminaByPlayer.values().forEach(Stamina::shutdown);
        staminaByPlayer.clear();
    }

    private Stamina stamina(Player player) {
        return staminaByPlayer.computeIfAbsent(player, Stamina::new);
    }

    private void teleport(Player player, int x, int y, int z) {
        player.teleport(new Location(player.getWorld(), x, y, z));
    }

    private void look(Player player, int yaw, int pitch) {
        player.setRotation(yaw, pitch);
    }
}
