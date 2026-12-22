package me.anjurine.ravengard.management.status;

import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;

public final class Health {
    private static final int HEALTH_SCALE = 5;

    private Health() {}

    public static int points(double health) {
        return (int) Math.round(health * HEALTH_SCALE);
    }

    public static double maximum(Player player) {
        var attribute = player.getAttribute(Attribute.MAX_HEALTH);
        return attribute == null ? 20.0 : attribute.getValue();
    }

    public static void regenerate(Player player) {
        if (player.isDead() || player.getHealth() >= maximum(player)) {
            return;
        }

        final double regenPerSecond = 1.0;
        player.heal(regenPerSecond / HEALTH_SCALE);
    }
}
