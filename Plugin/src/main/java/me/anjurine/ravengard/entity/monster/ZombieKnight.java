package me.anjurine.ravengard.entity.monster;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.animation.AnimationRegistry;
import me.anjurine.ravengard.entity.animation.EntityAnimation;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;

import java.util.concurrent.ThreadLocalRandom;

public final class ZombieKnight extends MonsterEntity {
    private static final String MODEL = "zombie_knight";
    private static final String WALK_ANIMATION = "zombie_knight_walk";
    private static final String[] ATTACK_ANIMATIONS = {
            "zombie_knight_attack",
            "zombie_knight_attack_heavy",
    };
    private static final double MAX_HEALTH = 100.0;

    private int attackTicksRemaining;

    public ZombieKnight(EntityManager manager, Location feet) {
        super(manager, feet, MODEL, MAX_HEALTH);
    }

    @Override
    public float interactionWidth() {
        return 0.7f;
    }

    @Override
    public float interactionHeight() {
        return 1.9f;
    }

    @Override
    protected void createContents() {
        createModel();
        playImmediately(walkAnimation());
    }

    @Override
    public void tick() {
        super.tick();
        if (attackTicksRemaining > 0) {
            attackTicksRemaining--;
            return;
        }
        if (!isAnimating()) playImmediately(walkAnimation());
    }

    @Override
    public void onInteract(Player player, EquipmentSlot hand) {
        if (attackTicksRemaining > 0) return;
        String clipId = ATTACK_ANIMATIONS[ThreadLocalRandom.current().nextInt(ATTACK_ANIMATIONS.length)];
        attackTicksRemaining = AnimationRegistry.get(clipId).durationTicks();
        playImmediately(animation(AnimationRegistry.get(clipId)));
    }

    @Override
    protected EntityAnimation hitAnimation() {
        return new NoopHitAnimation();
    }

    private EntityAnimation walkAnimation() {
        return animation(AnimationRegistry.get(WALK_ANIMATION));
    }
}
