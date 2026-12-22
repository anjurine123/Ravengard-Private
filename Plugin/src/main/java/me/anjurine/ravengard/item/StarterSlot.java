package me.anjurine.ravengard.item;

import me.anjurine.ravengard.management.item.ItemRegistry;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class StarterSlot {
    private final String id;
    private final ItemStack template;

    public StarterSlot(String id, ItemStack template) {
        this.id = id;
        this.template = template;
    }

    public ItemStack getTemplate() {
        return template;
    }

    public ItemStack create(World world) {
        return ItemRegistry.create(id);
    }

    public static String idOf(ItemStack item) {
        return ItemRegistry.idOf(item);
    }

    public final boolean matches(ItemStack item) {
        if (item == null || item.isEmpty()) return false;
        String itemId = idOf(item);
        return itemId == null ? matchesLegacy(item) : id.equals(itemId);
    }

    // Items issued before JSON registration have no persistent ID.
    public boolean matchesLegacy(ItemStack item) {
        return template.equals(item);
    }

    public void place(Player player, int index, World world) {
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
