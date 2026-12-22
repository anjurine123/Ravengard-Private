package me.anjurine.ravengard.item;

import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

class StarterSlot {
    protected final ItemStack template;

    StarterSlot(ItemStack template) {
        this.template = template;
    }

    ItemStack create(World world) {
        return template.clone();
    }

    boolean matches(ItemStack item) {
        return template.equals(item);
    }

    void place(Player player, int index, World world) {
        var inventory = player.getInventory();
        ItemStack previous = inventory.getItem(index);
        ItemStack item = create(world);
        if (item.isSimilar(previous) || matches(player.getItemOnCursor())) return;

        // Move the existing item back instead of granting a second copy.
        for (int i = 0; i < inventory.getSize(); i++) {
            if (matches(inventory.getItem(i))) {
                if (i != index) inventory.setItem(i, previous);
                inventory.setItem(index, item);
                return;
            }
        }
        if (previous != null) {
            int empty = inventory.firstEmpty();
            if (empty == -1) return;
            inventory.setItem(empty, previous);
        }
        inventory.setItem(index, item);
    }
}
