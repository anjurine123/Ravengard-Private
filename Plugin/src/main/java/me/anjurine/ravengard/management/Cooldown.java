package me.anjurine.ravengard.management;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

public class Cooldown {
    private final NamespacedKey keyCooldown;

    public Cooldown(Plugin plugin) {
        this.keyCooldown = new NamespacedKey(plugin, "hand_cooldown");
    }

    public void update(Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        boolean isEmpty = mainHand.getType().isAir() || mainHand == ItemStack.empty();

        AttributeInstance attackSpeed = player.getAttribute(Attribute.ATTACK_SPEED);
        if (attackSpeed == null) return;
        AttributeModifier existingModifier = attackSpeed.getModifier(keyCooldown);
        if (existingModifier != null) {
            attackSpeed.removeModifier(existingModifier);
        }
        if (isEmpty) {
            AttributeModifier modifier = new AttributeModifier(
                    keyCooldown,
                    1024.0,
                    AttributeModifier.Operation.ADD_NUMBER
            );
            attackSpeed.addModifier(modifier);
        }
    }
}
