package me.anjurine.ravengard;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import me.anjurine.ravengard.management.item.kits.StarterKit;
import me.anjurine.ravengard.management.Cooldown;
import me.anjurine.ravengard.management.Hud;
import me.anjurine.ravengard.management.status.Health;
import me.anjurine.ravengard.management.status.Stamina;
import me.anjurine.ravengard.entity.prop.door.DoorConfig;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSprintEvent;
import org.bukkit.event.world.WorldLoadEvent;

import java.util.HashMap;
import java.util.Map;

public class Listener implements org.bukkit.event.Listener {
    private final Hud hud;
    private final Cooldown cooldown;
    private final DoorConfig doors;
    private final Map<Player, Stamina> staminaByPlayer = new HashMap<>();

    public Listener(Hud hud, Cooldown cooldown, DoorConfig doors) {
        this.hud = hud;
        this.cooldown = cooldown;
        this.doors = doors;
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        doors.ensureWorld(event.getWorld());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        teleport(player, 5, 66, 0);
        doors.ensureWorld(player.getWorld());
        look(player, 90, 0);
        hud.update(player, Stamina.StaminaBar.read(player));
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        doors.ensureWorld(event.getPlayer().getWorld());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        staminaByPlayer.remove(event.getPlayer());
        hud.remove(event.getPlayer());
    }

    @EventHandler
    public void onTick(ServerTickEndEvent event) {
        final int doorUpdateTicks = 5;
        if (event.getTickNumber() % doorUpdateTicks == 0) doors.update();
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setFoodLevel(20);
            player.setSaturation(0);
            Stamina.StaminaBar bar = stamina(player).tick();
            hud.update(player, bar);
            cooldown.update(player);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onRegainHealth(EntityRegainHealthEvent event) {
        RegainReason reason = event.getRegainReason();
        if (event.getEntity() instanceof Player && (reason == RegainReason.REGEN || reason == RegainReason.SATIATED)) {
            event.setAmount(1f / Health.HEALTH_SCALE);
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
    public void onEntityAdded(EntityAddToWorldEvent event) {
        if (event.getEntity() instanceof Item item) {
            item.setUnlimitedLifetime(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        // Respawn supplies the kit again, so it shouldn't also drop on the ground.
        if (!event.getKeepInventory()) {
            event.getDrops().removeIf(StarterKit::contains);
        }
    }

    @EventHandler
    public void onRespawn(PlayerPostRespawnEvent event) {
        Player player = event.getPlayer();
        stamina(player).refill();
        StarterKit.give(player, player.getWorld());
    }

    @EventHandler(ignoreCancelled = true)
    public void onTp(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        player.getAttribute(Attribute.MAX_HEALTH).setBaseValue(40);
        player.setHealth(40);
        stamina(player).refill();
        player.setLevel(0);
        StarterKit.give(player, event.getTo().getWorld());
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
