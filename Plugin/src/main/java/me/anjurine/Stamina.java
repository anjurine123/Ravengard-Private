package me.anjurine;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

import java.util.Objects;

final class Stamina {
    // Only mob AI uses temptation range. Players have no native stamina attribute.
    private static final Attribute MAX_STAMINA = Attribute.TEMPT_RANGE;
    private static final int DEFAULT_MAX = 100;

    private Stamina() {}

    static AttributeInstance maxAttribute(Player player) {
        AttributeInstance attribute = player.getAttribute(MAX_STAMINA);
        if (attribute == null) {
            player.registerAttribute(MAX_STAMINA);
            attribute = Objects.requireNonNull(player.getAttribute(MAX_STAMINA));
            attribute.setBaseValue(DEFAULT_MAX);
        }
        return attribute;
    }

    static void refill(Player player) {
        maxAttribute(player);
        player.setExp(1.0f);
    }
}
