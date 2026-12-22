package me.anjurine;

import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;

final class Health {
    private static final int HEALTH_SCALE = 5;

    private Health() {}

    static int points(double health) {
        return (int) Math.round(health * HEALTH_SCALE);
    }

    static double maximum(Player player) {
        var attribute = player.getAttribute(Attribute.MAX_HEALTH);
        return attribute == null ? 20.0 : attribute.getValue();
    }

    static void regenerate(Player player) {
        if (player.isDead() || player.getHealth() >= maximum(player)) {
            return;
        }

        final double regenPerSecond = 1.0;
        player.heal(regenPerSecond / HEALTH_SCALE);
    }
}
