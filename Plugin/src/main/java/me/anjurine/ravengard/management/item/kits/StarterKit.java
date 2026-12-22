package me.anjurine.ravengard.management.item.kits;

import me.anjurine.ravengard.item.*;
import me.anjurine.ravengard.management.item.ItemRegistry;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;

public final class StarterKit {
    private static Map<Integer, StarterSlot> slots = Map.of();
    private static Map<String, StarterSlot> items = Map.of();

    private StarterKit() {}

    public static void load(Path file) {
        ItemRegistry.load(file);

        Map<String, StarterSlot> byId = new LinkedHashMap<>();
        ItemRegistry.ids().forEach(id -> byId.put(id, new StarterSlot(id, ItemRegistry.get(id))));

        // Slot bindings are declared here, not in the item registry.
        Map<Integer, StarterSlot> bySlot = new LinkedHashMap<>();
        bind(bySlot, byId, 9, "neck_slot", (id, item) -> new AccessorySlot(id, item, "neck"));
        bind(bySlot, byId, 10, "earring_slot", (id, item) -> new AccessorySlot(id, item, "earrings"));
        bind(bySlot, byId, 11, "belt_slot", (id, item) -> new AccessorySlot(id, item, "belts"));
        bind(bySlot, byId, 12, "ring_slot", (id, item) -> new AccessorySlot(id, item, "rings"));
        bind(bySlot, byId, 0, "rusty_sword", StarterSlot::new);
        bind(bySlot, byId, 8, "middle_compass", (id, item) -> new CompassSlot(id, item, 0, 0));
        bind(bySlot, byId, 39, "raven_hat", LockedSlot::new);
        bind(bySlot, byId, 38, "tunic", StarterSlot::new);
        bind(bySlot, byId, 37, "reinforced_pants", StarterSlot::new);
        bind(bySlot, byId, 36, "old_boots", StarterSlot::new);

        slots = bySlot;
        items = byId;
    }

    private static void bind(Map<Integer, StarterSlot> slots, Map<String, StarterSlot> items, int index, String id,
                             BiFunction<String, ItemStack, StarterSlot> factory) {
        StarterSlot existing = items.get(id);
        if (existing == null) throw new IllegalArgumentException("Unknown item: " + id);
        if (index < 0 || index > 40) throw new IllegalArgumentException("Invalid slot: " + index);
        StarterSlot slot = factory.apply(id, existing.getTemplate());
        if (slots.put(index, slot) != null) throw new IllegalArgumentException("Duplicate slot: " + index);
        items.put(id, slot);
    }

    public static void give(Player player, World world) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getSize(); i++) {
            StarterSlot slot = find(inventory.getItem(i));
            if (slot instanceof AccessorySlot && slots.get(i) != slot) inventory.setItem(i, null);
        }
        slots.forEach((index, slot) -> slot.place(player, index, world));
    }

    private static StarterSlot find(ItemStack item) {
        if (item == null || item.isEmpty()) return null;
        String id = StarterSlot.idOf(item);
        if (id != null) return items.get(id);
        for (StarterSlot slot : items.values()) {
            if (slot.matchesLegacy(item)) return slot;
        }
        return null;
    }

    public static LockedSlot lockedSlot(int index) {
        return slots.get(index) instanceof LockedSlot slot ? slot : null;
    }

    public static boolean isLockedItem(ItemStack item) {
        return find(item) instanceof LockedSlot;
    }

    public static boolean contains(ItemStack item) {
        return find(item) != null;
    }
}
