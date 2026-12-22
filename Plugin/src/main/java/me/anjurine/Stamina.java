package me.anjurine;

import net.kyori.adventure.util.Ticks;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

import java.util.Objects;

final class Stamina {
    private static final Attribute MAX_STAMINA = Attribute.TEMPT_RANGE;

    private static final double SPRINT_COST_PER_TICK = 0.25;
    private static final int REGEN_DELAY = 2 * Ticks.TICKS_PER_SECOND;
    private static final int REGEN_INTERVAL = 5;
    private static final int REGEN_AMOUNT = 5;
    private static final int RESUME_THRESHOLD = 2;

    private final Player player;
    private final SprintLock sprintLock = new SprintLock();
    private int ticksUntilRegen = REGEN_DELAY;

    Stamina(Player player) {
        this.player = player;
    }

    boolean canSprint() {
        return canSprint(StaminaBar.read(player));
    }

    private boolean canSprint(StaminaBar bar) {
        return !sprintLock.isActive() && bar.current() > 0;
    }

    StaminaBar tick() {
        StaminaBar bar = StaminaBar.read(player);
        if (player.isDead()) {
            return bar;
        }

        if (player.isSprinting() && canSprint(bar)) {
            ticksUntilRegen = REGEN_DELAY;
            bar = bar.change(player, -SPRINT_COST_PER_TICK);
        } else if (bar.current() < bar.maximum() && --ticksUntilRegen == 0) {
            bar = bar.change(player, REGEN_AMOUNT);
            ticksUntilRegen = bar.current() == bar.maximum() ? REGEN_DELAY : REGEN_INTERVAL;
        }

        int threshold = Math.min(RESUME_THRESHOLD, bar.maximum());
        if (bar.current() == 0 || (sprintLock.isActive() && bar.current() < threshold)) {
            sprintLock.apply(player);
        } else {
            sprintLock.release(player);
        }
        return bar;
    }

    void refill() {
        ticksUntilRegen = REGEN_DELAY;
        StaminaBar.fill(player);
        sprintLock.release(player);
    }

    void shutdown() {
        sprintLock.release(player);
    }

    record StaminaBar(double current, int maximum) {
        private static final int UNITS_PER_POINT = 4;

        static StaminaBar read(Player player) {
            int maximum = (int) Math.round(maxAttribute(player).getValue());
            // Round away float error when reading the XP bar back from Minecraft.
            int units = Math.round(player.getExp() * maximum * UNITS_PER_POINT);
            return new StaminaBar((double) units / UNITS_PER_POINT, maximum);
        }

        static AttributeInstance maxAttribute(Player player) {
            AttributeInstance attribute = player.getAttribute(MAX_STAMINA);
            if (attribute == null) {
                player.registerAttribute(MAX_STAMINA);
                attribute = Objects.requireNonNull(player.getAttribute(MAX_STAMINA));
                attribute.setBaseValue(100);
            }
            return attribute;
        }

        static void fill(Player player) {
            player.setExp(1.0f);
        }

        StaminaBar change(Player player, double delta) {
            double points = Math.clamp(current + delta, 0, maximum);
            player.setExp(maximum == 0 ? 0 : (float) (points / maximum));
            return new StaminaBar(points, maximum);
        }
    }
}
