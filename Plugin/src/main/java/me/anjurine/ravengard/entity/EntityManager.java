package me.anjurine.ravengard.entity;

import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import me.anjurine.ravengard.management.item.ItemRegistry;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.WorldUnloadEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class EntityManager implements Listener {
    private final Set<RavengardEntity> entities = new LinkedHashSet<>();
    private final Map<UUID, RavengardEntity> byHandle = new HashMap<>();
    private final Map<UUID, Integer> lastAttack = new HashMap<>();

    public <T extends RavengardEntity> T register(T entity) {
        if (!entities.add(entity)) return entity;
        try {
            entity.spawn();
        } catch (RuntimeException e) {
            unregister(entity);
            throw e;
        }
        return entity;
    }

    public void unregister(RavengardEntity entity) {
        if (entities.remove(entity)) entity.despawn();
    }

    public List<RavengardEntity> entities() {
        return List.copyOf(entities);
    }

    public RavengardEntity find(Entity handle) {
        return byHandle.get(handle.getUniqueId());
    }

    public void clear() {
        for (RavengardEntity entity : List.copyOf(entities)) {
            unregister(entity);
        }
    }

    void bind(Entity handle, RavengardEntity entity) {
        byHandle.put(handle.getUniqueId(), entity);
    }

    void unbind(List<Entity> handles) {
        for (Entity handle : handles) {
            byHandle.remove(handle.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Interaction box) || !(event.getDamager() instanceof Player player)) return;
        RavengardEntity entity = find(box);
        if (!(entity instanceof Attackable target) || !entity.isAlive()) return;
        event.setCancelled(true);
        if (player.isDead() || player.getGameMode() == GameMode.SPECTATOR) return;
        double damage = ItemRegistry.damageOf(player.getInventory().getItemInMainHand());
        if (damage <= 0) return;

        final int cooldownTicks = 10;
        int tick = Bukkit.getCurrentTick();
        UUID id = player.getUniqueId();
        Integer previous = lastAttack.get(id);
        if (previous != null && tick - previous < cooldownTicks) return;
        lastAttack.put(id, tick);
        final float fullCharge = 0.95f;
        if (player.getAttackCooldown() < fullCharge) damage *= ThreadLocalRandom.current().nextDouble(0.10, 0.11);
        // Interaction attacks are cancelled above, so vanilla won't reset the charge.
        player.resetCooldown();
        target.onAttack(player, damage);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastAttack.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractAtEntityEvent event) {
        RavengardEntity entity = find(event.getRightClicked());
        if (!(entity instanceof Interactable interactable) || !entity.isAlive()) return;
        event.setCancelled(true);
        interactable.onInteract(event.getPlayer(), event.getHand());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWorldUnload(WorldUnloadEvent event) {
        for (RavengardEntity entity : List.copyOf(entities)) {
            if (entity.world() == event.getWorld()) unregister(entity);
        }
    }

    @EventHandler
    public void onTick(ServerTickEndEvent event) {
        if (entities.isEmpty()) return;
        for (RavengardEntity entity : new ArrayList<>(entities)) {
            if (!entity.isAlive()) continue;
            if (!entity.handlesValid()) {
                unregister(entity);
                continue;
            }
            entity.tick();
        }
    }
}
