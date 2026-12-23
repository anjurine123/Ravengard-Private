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
    private record Entry(ItemStack template, ItemDefinition definition) {}

    private static final NamespacedKey ITEM_ID = new NamespacedKey("ravengard", "item_id");
    private static Map<String, Entry> items = Map.of();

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

        Map<String, Entry> registered = new LinkedHashMap<>();
        config.items.forEach((id, definition) -> {
            try {
                if (id.isBlank()) throw new IllegalArgumentException("Empty item ID");
                ItemStack template = definition.build(id, config.badges == null ? Map.of() : config.badges);
                registered.put(id, new Entry(template, definition));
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
        Entry entry = items.get(id);
        if (entry == null) throw new IllegalArgumentException("Unknown item: " + id);
        return entry.template;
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

    private static ItemDefinition definitionOf(ItemStack item) {
        String id = idOf(item);
        Entry entry = id == null ? null : items.get(id);
        return entry == null ? null : entry.definition;
    }

    public static int valueOf(ItemStack item) {
        ItemDefinition definition = definitionOf(item);
        return definition == null || definition.value() == null ? 0 : definition.value();
    }

    public static int damageOf(ItemStack item) {
        ItemDefinition definition = definitionOf(item);
        return definition == null || definition.damage() == null ? 0 : definition.damage();
    }

    public static String swingSoundOf(ItemStack item) {
        ItemDefinition definition = definitionOf(item);
        return definition == null || definition.swingSound() == null || definition.swingSound().isBlank()
                ? null : definition.swingSound();
    }
}
