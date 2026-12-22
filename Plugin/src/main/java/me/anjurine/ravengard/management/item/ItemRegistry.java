package me.anjurine.ravengard.management.item;

import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class ItemRegistry {
    private record Config(Map<String, String> badges, Map<String, ItemDefinition> items) {}

    private static final NamespacedKey ITEM_ID = new NamespacedKey("ravengard", "item_id");
    private static Map<String, ItemStack> items = Map.of();

    private ItemRegistry() {}

    public static void load(Path file) {
        Config config;
        try (var reader = Files.newBufferedReader(file)) {
            config = new GsonBuilder().setStrictness(Strictness.STRICT).create().fromJson(reader, Config.class);
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Cannot read " + file, e);
        }
        if (config == null || config.items == null || config.items.isEmpty()) {
            throw new IllegalArgumentException(file + ": missing items");
        }

        Map<String, ItemStack> registered = new LinkedHashMap<>();
        config.items.forEach((id, definition) -> {
            try {
                if (id.isBlank()) throw new IllegalArgumentException("Empty item ID");
                registered.put(id, definition.build(id, config.badges == null ? Map.of() : config.badges));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException(file + " [" + id + "]: " + e.getMessage(), e);
            }
        });
        // Publish only a fully validated registry.
        items = registered;
    }

    public static Set<String> ids() {
        return items.keySet();
    }

    public static ItemStack get(String id) {
        ItemStack item = items.get(id);
        if (item == null) throw new IllegalArgumentException("Unknown item: " + id);
        return item;
    }

    public static ItemStack create(String id) {
        ItemStack item = get(id).clone();
        item.editPersistentDataContainer(data -> data.set(ITEM_ID, PersistentDataType.STRING, id));
        return item;
    }

    public static String idOf(ItemStack item) {
        if (item == null || item.isEmpty()) return null;
        return item.getPersistentDataContainer().get(ITEM_ID, PersistentDataType.STRING);
    }
}
