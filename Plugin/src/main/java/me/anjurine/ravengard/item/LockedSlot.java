package me.anjurine.ravengard.item;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public class LockedSlot extends StarterSlot {
    public LockedSlot(String id, ItemStack template) {
        super(id, template);
    }

    public void handleClick(InventoryClickEvent event, PlayerInventory inventory) {
        event.setCancelled(true);
    }
}
