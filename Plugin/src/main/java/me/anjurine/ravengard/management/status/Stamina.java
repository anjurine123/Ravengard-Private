package me.anjurine.ravengard.management.status;

import me.anjurine.ravengard.management.SprintLock;
import net.kyori.adventure.util.Ticks;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

import java.util.Objects;

import static me.anjurine.ravengard.attribute.Stamina.MAX_STAMINA;

public final class Stamina {
    private final Player player;
    private final SprintLock sprintLock = new SprintLock();
    private int ticksUntilRegen;

    public Stamina(Player player) {
        this.player = player;
    }

    public boolean canSprint() {
        return canSprint(StaminaBar.read(player));
    }

    private boolean canSprint(StaminaBar bar) {
        return !sprintLock.isActive() && bar.current() > 0;
    }

    int firstRegenDelay = 2 * Ticks.TICKS_PER_SECOND;

    public StaminaBar tick() {
        StaminaBar bar = StaminaBar.read(player);
        if (player.isDead()) {
            return bar;
        }

        if (player.isSprinting() && canSprint(bar)) {
            final double sprintCostPerTick = 0.25;
            ticksUntilRegen = firstRegenDelay;
            bar = bar.change(player, -sprintCostPerTick);
        } else if (bar.current() < bar.maximum() && --ticksUntilRegen == 0) {
            final int regenAmount = 5;
            final int regenIntervalTicks = 4;
            bar = bar.change(player, regenAmount);
            ticksUntilRegen = bar.current() == bar.maximum() ? firstRegenDelay : regenIntervalTicks;
        }

        final int resumeThreshold = 2;
        int threshold = Math.min(resumeThreshold, bar.maximum());
        if (bar.current() == 0 || (sprintLock.isActive() && bar.current() < threshold)) {
            sprintLock.apply(player);
        } else {
            sprintLock.release(player);
        }
        return bar;
    }

    public void refill() {
        ticksUntilRegen = firstRegenDelay;
        StaminaBar.fill(player);
        sprintLock.release(player);
    }

    public void shutdown() {
        sprintLock.release(player);
    }

    public record StaminaBar(double current, int maximum) {
        public static StaminaBar read(Player player) {
            int maximum = (int) Math.round(maxAttribute(player).getValue());
            // Round away float error when reading the XP bar back from Minecraft.
            final int unitsPerPoint = 4;
            int units = Math.round(player.getExp() * maximum * unitsPerPoint);
            return new StaminaBar((double) units / unitsPerPoint, maximum);
        }

        public static AttributeInstance maxAttribute(Player player) {
            AttributeInstance attribute = player.getAttribute(MAX_STAMINA);
            if (attribute == null) {
                final int defaultMaxStamina = 100;
                player.registerAttribute(MAX_STAMINA);
                attribute = Objects.requireNonNull(player.getAttribute(MAX_STAMINA));
                attribute.setBaseValue(defaultMaxStamina);
            }
            return attribute;
        }

        public static void fill(Player player) {
            player.setExp(1.0f);
            player.setLevel(0);
        }

        public StaminaBar change(Player player, double delta) {
            double points = Math.clamp(current + delta, 0, maximum);
            player.setExp(maximum == 0 ? 0 : (float) (points / maximum));
            player.setLevel(0);
            return new StaminaBar(points, maximum);
        }
    }
}
