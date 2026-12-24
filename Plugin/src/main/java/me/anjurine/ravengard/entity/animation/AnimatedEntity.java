package me.anjurine.ravengard.entity.animation;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.InteractiveEntity;
import org.bukkit.Bukkit;
import org.bukkit.Location;

public abstract class AnimatedEntity extends InteractiveEntity {
    private EntityAnimation animation;
    private int lastFrameTick;

    protected AnimatedEntity(EntityManager manager, Location anchor) {
        super(manager, anchor);
    }

    public boolean isAnimating() {
        return animation != null;
    }

    protected final boolean isPlaying(EntityAnimation clip) {
        return animation != null && animation == clip;
    }

    protected final void play(EntityAnimation animation) {
        this.animation = animation;
        lastFrameTick = Bukkit.getCurrentTick() - 1;
    }

    protected final void playImmediately(EntityAnimation animation) {
        play(animation);
        advanceAnimation();
    }

    protected final void stopAnimation() {
        animation = null;
    }

    @Override
    public void tick() {
        super.tick();
        advanceAnimation();
    }

    private void advanceAnimation() {
        if (animation == null) return;
        int tick = Bukkit.getCurrentTick();
        // An immediate first frame must survive the end-of-tick update.
        if (lastFrameTick == tick) return;
        lastFrameTick = tick;
        if (animation.advance()) animation = null;
    }
}
