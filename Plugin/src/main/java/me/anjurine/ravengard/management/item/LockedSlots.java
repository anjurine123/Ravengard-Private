package me.anjurine.ravengard.management.item;

import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import io.papermc.paper.event.player.PlayerPickItemEvent;
import io.papermc.paper.event.player.PlayerSwapWithEquipmentSlotEvent;
import me.anjurine.ravengard.item.LockedSlot;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.PlayerInventory;

import static me.anjurine.ravengard.management.item.kits.StarterKit.isLockedItem;
import static me.anjurine.ravengard.management.item.kits.StarterKit.lockedSlot;

public final class LockedSlots implements Listener {
    private static boolean isLocked(int slot) {
        return lockedSlot(slot) != null;
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        // A number key can move the compass even when clicking in a chest.
        if (isLocked(event.getHotbarButton()) || isLockedItem(event.getCursor())) {
            event.setCancelled(true);
            return;
        }
        if (!(event.getClickedInventory() instanceof PlayerInventory inventory)) return;

        LockedSlot slot = lockedSlot(event.getSlot());
        if (slot != null) slot.handleClick(event, inventory);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        var view = event.getView();
        for (int raw : event.getRawSlots()) {
            if (view.getInventory(raw) instanceof PlayerInventory && isLocked(view.convertSlot(raw))) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPick(PlayerPickItemEvent event) {
        if (isLocked(event.getSourceSlot()) || isLocked(event.getTargetSlot())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (isLockedItem(event.getItemDrop().getItemStack())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        if (isLocked(event.getPlayer().getInventory().getHeldItemSlot())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEquip(PlayerSwapWithEquipmentSlotEvent event) {
        if (isLockedItem(event.getItemToSwap())) event.setCancelled(true);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick() || event.getHand() != EquipmentSlot.HAND) return;
        if (!isLocked(event.getPlayer().getInventory().getHeldItemSlot())) return;

        // Prevent retargeting the compass or depositing it, while still allowing chests to open.
        event.setUseItemInHand(Event.Result.DENY);
        if (event.getClickedBlock() != null && event.getClickedBlock().getType() == Material.DECORATED_POT) {
            event.setUseInteractedBlock(Event.Result.DENY);
        }
    }

    // Managed props consume the interaction before we block use of a locked item.
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractAtEntityEvent event) {
        if (event.getHand() == EquipmentSlot.HAND && isLocked(event.getPlayer().getInventory().getHeldItemSlot())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onSlotChange(PlayerInventorySlotChangeEvent event) {
        int index = event.getSlot();
        LockedSlot slot = lockedSlot(index);
        Player player = event.getPlayer();
        if (slot == null || !event.getNewItemStack().isEmpty() || player.isDead()) return;

        // The slot may already have been refilled by another inventory update.
        if (player.getInventory().getItem(index) == null) {
            player.getInventory().setItem(index, slot.create(player.getWorld()));
        }
    }
}
