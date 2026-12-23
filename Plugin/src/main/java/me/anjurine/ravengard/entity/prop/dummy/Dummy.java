package me.anjurine.ravengard.entity.prop.dummy;

import me.anjurine.ravengard.entity.CombatEntity;
import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.animation.AnimationRegistry;
import me.anjurine.ravengard.entity.animation.EntityAnimation;
import org.bukkit.Location;

public final class Dummy extends CombatEntity {
    private static final String HIT_ANIMATION = "training_dummy_hit";

    public Dummy(EntityManager manager, Location feet) {
        super(manager, feet, "training_dummy", Double.POSITIVE_INFINITY);
    }

    @Override
    public float interactionWidth() {
        return 0.6f;
    }

    @Override
    public float interactionHeight() {
        return 1.8f;
    }

    @Override
    protected void createContents() {
        createModel();
    }

    @Override
    protected EntityAnimation hitAnimation() {
        return animation(AnimationRegistry.get(HIT_ANIMATION));
    }
}
