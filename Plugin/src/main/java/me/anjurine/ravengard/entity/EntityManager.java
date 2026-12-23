package me.anjurine.ravengard.entity;

import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import io.papermc.paper.event.player.PlayerArmSwingEvent;
import me.anjurine.ravengard.entity.npc.NpcEntity;
import me.anjurine.ravengard.management.item.ItemRegistry;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.util.Vector;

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
    private final Map<UUID, Integer> lastSwingSound = new HashMap<>();
    private static final float FULL_CHARGE = 0.99f;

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
        if (entity == null || !entity.isAlive()) return;
        if (!(entity instanceof Attackable) && !(entity instanceof NpcEntity)) return;
        event.setCancelled(true);
        if (player.isDead() || player.getGameMode() == GameMode.SPECTATOR) return;
        boolean charged = player.getAttackCooldown() >= FULL_CHARGE;
        // Use the lighter vanilla hit sound; avoid ENTITY_PLAYER_ATTACK_STRONG.
        playVanillaSwing(player);
        if (!(entity instanceof Attackable target)) return;

        ItemStack weapon = player.getInventory().getItemInMainHand();
        double damage = ItemRegistry.damageOf(weapon);
        if (damage <= 0) return;

        final int cooldownTicks = 10;
        int tick = Bukkit.getCurrentTick();
        UUID id = player.getUniqueId();
        Integer previous = lastAttack.get(id);
        if (previous != null && tick - previous < cooldownTicks) return;
        lastAttack.put(id, tick);
        if (!charged) damage *= ThreadLocalRandom.current().nextDouble(0.10, 0.11);
        if (charged) {
            playWeaponSwing(player, weapon);
            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1f, 1f);
            Location sweep = box.getLocation().add(0, box.getInteractionHeight() * 0.5, 0);
            Vector towardPlayer = player.getLocation().toVector().subtract(sweep.toVector()).setY(0);
            if (!towardPlayer.isZero()) sweep.add(towardPlayer.normalize().multiply(0.35));
            player.getWorld().spawnParticle(Particle.SWEEP_ATTACK, sweep, 1, 0, 0, 0, 0);
        }
        // Interaction attacks are cancelled above, so vanilla won't reset the charge.
        player.resetCooldown();
        target.onAttack(player, damage);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onArmSwing(PlayerArmSwingEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        if (player.isDead() || player.getGameMode() == GameMode.SPECTATOR) return;
        if (player.getAttackCooldown() < FULL_CHARGE) return;
        playWeaponSwing(player, player.getInventory().getItemInMainHand());
    }

    private void playVanillaSwing(Player player) {
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_WEAK, SoundCategory.PLAYERS, 1f, 1f);
    }

    private void playWeaponSwing(Player player, ItemStack weapon) {
        String swingSound = ItemRegistry.swingSoundOf(weapon);
        if (swingSound == null) return;
        UUID id = player.getUniqueId();
        int tick = Bukkit.getCurrentTick();
        if (Integer.valueOf(tick).equals(lastSwingSound.get(id))) return;
        lastSwingSound.put(id, tick);
        player.getWorld().playSound(player.getLocation(), swingSound, SoundCategory.PLAYERS, 1f, 1f);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        lastAttack.remove(id);
        lastSwingSound.remove(id);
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
