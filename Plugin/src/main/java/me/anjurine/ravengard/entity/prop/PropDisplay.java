package me.anjurine.ravengard.entity.prop;

import io.papermc.paper.datacomponent.DataComponentTypes;
import me.anjurine.ravengard.management.item.ItemDefinition;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;

public final class PropDisplay {
    private PropDisplay() {}

    public static void configure(ItemDisplay display, String model) {
        ItemStack item = ItemStack.of(Material.STICK);
        item.setData(DataComponentTypes.ITEM_MODEL, Key.key(ItemDefinition.PACK, model));
        display.setItemStack(item);
        display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
        display.setBillboard(Display.Billboard.FIXED);
        display.setShadowRadius(0f);
        display.setGravity(false);
        display.setInvulnerable(true);
        display.setSilent(true);
    }
}
