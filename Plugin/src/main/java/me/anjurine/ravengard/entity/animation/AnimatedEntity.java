package me.anjurine.ravengard.entity.animation;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.InteractiveEntity;
import org.bukkit.Location;

public abstract class AnimatedEntity extends InteractiveEntity {
    private EntityAnimation animation;

    protected AnimatedEntity(EntityManager manager, Location anchor) {
        super(manager, anchor);
    }

    public boolean isAnimating() {
        return animation != null;
    }

    protected final void play(EntityAnimation animation) {
        this.animation = animation;
    }

    protected final void stopAnimation() {
        animation = null;
    }

    @Override
    public void tick() {
        super.tick();
        if (animation != null && animation.advance()) {
            animation = null;
        }
    }
}
