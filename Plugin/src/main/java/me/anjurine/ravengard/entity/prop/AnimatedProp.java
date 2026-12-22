package me.anjurine.ravengard.entity.prop;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.animation.AnimatedEntity;
import org.bukkit.Location;
import org.bukkit.util.BlockVector;

import java.util.List;

public abstract class AnimatedProp extends AnimatedEntity {
    private final BlockBarrier barrier;

    protected AnimatedProp(EntityManager manager, Location anchor, List<BlockVector> cells) {
        super(manager, anchor);
        barrier = new BlockBarrier(anchor.getWorld(), cells);
    }

    protected final BlockBarrier barrier() {
        return barrier;
    }

    @Override
    protected void destroy() {
        barrier.restore();
    }
}
