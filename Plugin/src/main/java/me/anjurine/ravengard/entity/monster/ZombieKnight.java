package me.anjurine.ravengard.entity.monster;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.animation.AnimationRegistry;
import me.anjurine.ravengard.entity.animation.EntityAnimation;
import me.anjurine.ravengard.entity.model.ModelPart;
import me.anjurine.ravengard.management.item.ItemDefinition;
import net.kyori.adventure.key.Key;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.concurrent.ThreadLocalRandom;

import static io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL;

public final class ZombieKnight extends MonsterEntity {
    private static final String MODEL = "zombie_knight";
    private static final String WEAPON_PART = "item";
    private static final String WEAPON_DISPLAY = "weapon";
    private static final String WEAPON_MODEL = "item/weapons/swords/iron/iron_sword";
    private static final float[] WEAPON_PIVOT = {0.0625f, 0.075f, 0.040625f};
    private static final String WALK_ANIMATION = "zombie_knight_walk";
    private static final String HURT_SOUND = "entity.zombie.hurt";
    private static final String DEATH_SOUND = "entity.zombie.death";
    private static final String ATTACK_SOUND = "hypixel_ravengard:item.greatsword.swing";
    private static final String[] ATTACK_ANIMATIONS = {
            "zombie_knight_attack",
            "zombie_knight_attack_heavy",
    };
    private static final double MAX_HEALTH = 400.0;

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
        ModelPart weapon = part(
                WEAPON_DISPLAY,
                part(WEAPON_PART),
                WEAPON_PIVOT[0],
                WEAPON_PIVOT[1],
                WEAPON_PIVOT[2]
        );
        ItemStack sword = ItemStack.of(Material.IRON_SWORD);
        sword.setData(ITEM_MODEL, Key.key(ItemDefinition.PACK, WEAPON_MODEL));
        weapon.setItem(sword, ItemDisplay.ItemDisplayTransform.THIRDPERSON_RIGHTHAND);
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
        player.getWorld().playSound(anchor(), ATTACK_SOUND, SoundCategory.HOSTILE, 1f,
                clipId.endsWith("_heavy") ? 0.75f : 0.95f);
        playImmediately(animation(AnimationRegistry.get(clipId)));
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

    private EntityAnimation walkAnimation() {
        return animation(AnimationRegistry.get(WALK_ANIMATION));
    }
}
