package me.anjurine.ravengard.entity;

import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class EntityManager implements Listener {
    private final Set<RavengardEntity> entities = new LinkedHashSet<>();
    private final Map<UUID, RavengardEntity> byHandle = new HashMap<>();

    public <T extends RavengardEntity> T register(T entity) {
        if (entities.add(entity)) entity.spawn();
        return entity;
    }

    public void unregister(RavengardEntity entity) {
        if (entities.remove(entity)) entity.despawn();
    }

    public List<RavengardEntity> entities() {
        return List.copyOf(entities);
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
    public void onInteract(PlayerInteractAtEntityEvent event) {
        RavengardEntity entity = byHandle.get(event.getRightClicked().getUniqueId());
        if (!(entity instanceof Interactable interactable) || !entity.isAlive()) return;
        event.setCancelled(true);
        interactable.onInteract(event.getPlayer(), event.getHand());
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
