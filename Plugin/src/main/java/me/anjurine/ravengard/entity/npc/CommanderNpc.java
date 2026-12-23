package me.anjurine.ravengard.entity.npc;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.animation.AnimationRegistry;
import me.anjurine.ravengard.entity.animation.EntityAnimation;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;

public final class CommanderNpc extends NpcEntity {
    private static final String MODEL = "commander";
    private static final String IDLE_ANIMATION = "commander_idle";
    private static final String SAYING_ANIMATION = "commander_saying";

    private int sayingTicksRemaining;

    public CommanderNpc(EntityManager manager, Location feet) {
        super(manager, feet, MODEL);
    }

    @Override
    protected void createContents() {
        super.createContents();
        playImmediately(animation(AnimationRegistry.get(IDLE_ANIMATION)));
    }

    @Override
    public void tick() {
        super.tick();
        if (sayingTicksRemaining > 0) {
            sayingTicksRemaining--;
            return;
        }
        if (!isAnimating()) playImmediately(animation(AnimationRegistry.get(IDLE_ANIMATION)));
    }

    @Override
    public void onInteract(Player player, EquipmentSlot hand) {
        if (sayingTicksRemaining > 0) return;
        EntityAnimation saying = animation(AnimationRegistry.get(SAYING_ANIMATION));
        sayingTicksRemaining = AnimationRegistry.get(SAYING_ANIMATION).durationTicks();
        player.getWorld().playSound(player.getLocation(), "entity.villager", SoundCategory.PLAYERS, 1f, 1f);
        playImmediately(saying);
    }
}
