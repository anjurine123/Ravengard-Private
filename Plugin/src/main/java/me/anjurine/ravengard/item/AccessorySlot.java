package me.anjurine.ravengard.item;

import me.anjurine.ravengard.management.item.ItemDefinition;
import net.kyori.adventure.key.Key;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import static io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL;

public final class AccessorySlot extends LockedSlot {
    private final String modelPrefix;

    public AccessorySlot(String id, ItemStack template, String folder) {
        super(id, template);
        if (folder == null || folder.isBlank()) throw new IllegalArgumentException("Missing accepts");
        modelPrefix = "item/accessories/" + folder + "/";
    }

    private boolean accepts(ItemStack item) {
        if (item == null || item.isEmpty()) return false;
        Key model = item.getData(ITEM_MODEL);
        return model != null && model.namespace().equals(ItemDefinition.PACK)
                && model.value().startsWith(modelPrefix) && !model.value().endsWith("_greyed");
    }

    private boolean canSwap(ItemStack incoming, boolean vacant) {
        if (incoming == null || incoming.isEmpty()) return !vacant;
        return incoming.getAmount() == 1 && accepts(incoming);
    }

    @Override
    public void place(Player player, int index, World world) {
        if (!accepts(player.getInventory().getItem(index))) super.place(player, index, world);
    }

    @Override
    public void handleClick(InventoryClickEvent event, PlayerInventory inventory) {
        ItemStack cursor = event.getCursor();
        ItemStack current = event.getCurrentItem();
        boolean vacant = current == null || current.isEmpty() || matches(current);
        if (event instanceof InventoryCreativeEvent) {
            if (!canSwap(cursor, vacant)) event.setCancelled(true);
            return;
        }

        // Only a direct click can replace a pane. Never give the pane to the cursor.
        if (event.getClick() == ClickType.LEFT || event.getClick() == ClickType.RIGHT) {
            if (cursor.isEmpty() && !vacant) return;
            event.setCancelled(true);
            if (!accepts(cursor) || (!vacant && cursor.getAmount() > 1)) return;

            event.setCurrentItem(cursor.asOne());
            event.getView().setCursor(vacant ? cursor.asQuantity(cursor.getAmount() - 1) : current);
            return;
        }

        // Allow ordinary removal of real accessories, but never swap in an unrelated item.
        if (vacant) {
            event.setCancelled(true);
            return;
        }
        switch (event.getAction()) {
            case MOVE_TO_OTHER_INVENTORY, DROP_ONE_SLOT, DROP_ALL_SLOT -> { return; }
            case HOTBAR_SWAP -> {
                int key = event.getHotbarButton();
                ItemStack incoming = key < 0 ? inventory.getItemInOffHand() : inventory.getItem(key);
                if (canSwap(incoming, false)) return;
            }
        }
        event.setCancelled(true);
    }

}
