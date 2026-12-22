package me.anjurine.ravengard.entity.monster;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.animation.AnimatedEntity;
import org.bukkit.Location;

/**
 * Reserved branch for animated combat entities. Complex animation and AI are not implemented yet.
 */
public abstract class Monster extends AnimatedEntity {
    protected Monster(EntityManager manager, Location anchor) {
        super(manager, anchor);
    }
}
