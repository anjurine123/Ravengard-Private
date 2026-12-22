package me.anjurine.ravengard.management.status;

import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;

public final class Health {
    public static final int HEALTH_SCALE = 5;

    private Health() {}

    public static int points(double health) {
        return (int) Math.round(health * HEALTH_SCALE);
    }

    public static double maximum(Player player) {
        var attribute = player.getAttribute(Attribute.MAX_HEALTH);
        return attribute == null ? 20.0 : attribute.getValue();
    }
}
