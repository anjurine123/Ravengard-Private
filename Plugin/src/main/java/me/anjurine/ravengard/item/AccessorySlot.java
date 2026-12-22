package me.anjurine.ravengard.item;

import io.papermc.paper.datacomponent.item.ItemLore;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.List;

import static io.papermc.paper.datacomponent.DataComponentTypes.*;
import static net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY;
import static net.kyori.adventure.text.format.NamedTextColor.WHITE;

final class AccessorySlot extends LockedSlot {
    private static final String PACK = "hypixel_ravengard";
    private final String modelPrefix;

    AccessorySlot(String name, String icon, String folder) {
        super(placeholder(name, icon));
        modelPrefix = "item/accessories/" + folder + "/";
    }

    private boolean accepts(ItemStack item) {
        if (item == null || item.isEmpty()) return false;
        Key model = item.getData(ITEM_MODEL);
        return model != null && model.namespace().equals(PACK)
                && model.value().startsWith(modelPrefix) && !model.value().endsWith("_greyed");
    }

    private boolean canSwap(ItemStack incoming, boolean vacant) {
        if (incoming == null || incoming.isEmpty()) return !vacant;
        return incoming.getAmount() == 1 && accepts(incoming);
    }

    @Override
    void place(Player player, int index, World world) {
        if (!accepts(player.getInventory().getItem(index))) super.place(player, index, world);
    }

    @Override
    void handleClick(InventoryClickEvent event, PlayerInventory inventory) {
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

    private static ItemStack placeholder(String name, String model) {
        ItemStack item = ItemStack.of(Material.WHITE_STAINED_GLASS_PANE);
        item.setData(ITEM_NAME, Component.text(name + " Slot", WHITE));
        item.setData(ITEM_MODEL, Key.key(PACK, "gui/sprites/container/slot/slot_brown_" + model));
        item.setData(LORE, ItemLore.lore(List.of(
                Component.text("Place a compatible item into", DARK_GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("this slot to equip it.", DARK_GRAY).decoration(TextDecoration.ITALIC, false))));
        item.setData(MAX_STACK_SIZE, 1);
        return item;
    }
}
