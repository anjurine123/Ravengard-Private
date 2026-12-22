package me.anjurine.ravengard.item;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

class LockedSlot extends StarterSlot {
    LockedSlot(String id, ItemStack template) {
        super(id, template);
    }

    void handleClick(InventoryClickEvent event, PlayerInventory inventory) {
        event.setCancelled(true);
    }
}
