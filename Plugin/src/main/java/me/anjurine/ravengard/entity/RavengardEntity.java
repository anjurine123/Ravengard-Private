package me.anjurine.ravengard.entity;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public abstract class RavengardEntity {
    private final EntityManager manager;
    private final Location anchor;
    private final List<Entity> handles = new ArrayList<>();
    private boolean alive;

    protected RavengardEntity(EntityManager manager, Location anchor) {
        this.manager = manager;
        this.anchor = anchor.clone();
    }

    public Location anchor() {
        return anchor.clone();
    }

    protected final void setAnchorYaw(float yaw) {
        anchor.setYaw(yaw);
    }

    protected final void translate(Vector delta) {
        anchor.add(delta);
        onTranslate(delta);
    }

    protected void onTranslate(Vector delta) {}

    public World world() {
        return anchor.getWorld();
    }

    public boolean isAlive() {
        return alive;
    }

    final void spawn() {
        if (alive) return;
        alive = true;
        create();
    }

    final void despawn() {
        if (!alive) return;
        alive = false;
        destroy();
        manager.unbind(handles);
        // A temporarily untracked handle can be invalid but still present in its chunk.
        for (Entity handle : handles) handle.remove();
        handles.clear();
    }

    protected abstract void create();

    protected void destroy() {}

    public void tick() {}

    protected final void remove() {
        manager.unregister(this);
    }

    protected final void removeHandle(Entity handle) {
        if (!handles.remove(handle)) return;
        manager.unbind(List.of(handle));
        handle.remove();
    }

    boolean handlesValid() {
        for (Entity handle : handles) {
            if (!handle.isValid()) return false;
        }
        return true;
    }

    protected final <T extends Entity> T spawn(Location location, Class<T> type, Consumer<T> setup) {
        T entity = location.getWorld().spawn(location, type, handle -> {
            handle.setPersistent(false);
            setup.accept(handle);
        });
        handles.add(entity);
        manager.bind(entity, this);
        return entity;
    }
}
