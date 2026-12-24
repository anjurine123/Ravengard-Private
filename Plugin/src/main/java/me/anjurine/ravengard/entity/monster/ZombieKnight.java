package me.anjurine.ravengard.entity.monster;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.animation.AnimationRegistry;
import me.anjurine.ravengard.entity.animation.EntityAnimation;
import me.anjurine.ravengard.entity.model.ModelPart;
import me.anjurine.ravengard.management.item.ItemDefinition;
import me.anjurine.ravengard.management.item.ItemRegistry;
import net.kyori.adventure.key.Key;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;

import java.util.concurrent.ThreadLocalRandom;

import static io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL;

public final class ZombieKnight extends MonsterEntity {
    private static final String MODEL = "zombie_knight";
    private static final String WEAPON_PART = "item";
    private static final String WEAPON_DISPLAY = "weapon";
    private static final float[] WEAPON_PIVOT = {0.0625f, 0.075f, 0.040625f};

    private static final String HURT_SOUND = "entity.zombie.hurt";
    private static final String DEATH_SOUND = "entity.zombie.death";
    private static final String ATTACK_SOUND = "hypixel_ravengard:item.sword.swing";

    private static final String WALK_ANIMATION = "zombie_knight_walk";
    private static final String ATTACK_ANIMATION = "zombie_knight_attack";
    private static final String HEAVY_ATTACK_ANIMATION = "zombie_knight_attack_heavy";

    private static final double MAX_HEALTH = 1000.0;

    private int walkFrame;
    private ItemStack sword;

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
        ModelPart weapon = part(
                WEAPON_DISPLAY,
                part(WEAPON_PART),
                WEAPON_PIVOT[0],
                WEAPON_PIVOT[1],
                WEAPON_PIVOT[2]
        );
        sword = ItemRegistry.create("iron_sword");
        weapon.setItem(sword, ItemDisplay.ItemDisplayTransform.THIRDPERSON_RIGHTHAND);
        applyFrame(AnimationRegistry.get(WALK_ANIMATION), 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!isAlive() || isDead() || isAnimating() || isAttacking()) return;
        var walk = AnimationRegistry.get(WALK_ANIMATION);
        walkFrame = isWalking() ? (walkFrame + 1) % walk.durationTicks() : 0;
        applyFrame(walk, walkFrame);
    }

    @Override
    protected Attack chooseAttack() {
        double weaponDamage = ItemRegistry.damageOf(sword);
        return ThreadLocalRandom.current().nextBoolean()
                ? new Attack(AnimationRegistry.get(ATTACK_ANIMATION), 8, weaponDamage * 0.97)
                : new Attack(AnimationRegistry.get(HEAVY_ATTACK_ANIMATION), 9, weaponDamage * 1.02);
    }

    @Override
    protected void playAttackSound(Attack attack) {
        world().playSound(anchor(), ATTACK_SOUND, SoundCategory.HOSTILE, 1f,
                attack.clip().id().equals(HEAVY_ATTACK_ANIMATION) ? 0.75f : 0.95f);
    }

    @Override
    protected EntityAnimation hitAnimation() {
        return new NoopHitAnimation();
    }

    @Override
    protected void playHurtSound() {
        world().playSound(anchor(), HURT_SOUND, SoundCategory.HOSTILE, 1f, voicePitch());
    }

    @Override
    protected void playDeathSound() {
        world().playSound(anchor(), DEATH_SOUND, SoundCategory.HOSTILE, 1f, voicePitch());
    }
}
