package me.anjurine.ravengard.item;

import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import io.papermc.paper.datacomponent.item.ItemLore;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import me.anjurine.ravengard.management.status.Health;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static io.papermc.paper.datacomponent.DataComponentTypes.*;
import static net.kyori.adventure.text.format.NamedTextColor.*;

public final class StarterKit {
    private static final Key FONT = pack("ravengard");
    private static final String COMMON = "\uE203";
    private static final String KNIGHT = "\uE210";
    private static final String SORCERER = "\uF23D";
    private static final Map<Integer, StarterSlot> SLOTS = createSlots();

    static final int SWORD_SLOT = 0, COMPASS_SLOT = 8;
    static final int NECK_SLOT = 9, EARRING_SLOT = 10, BELT_SLOT = 11, RING_SLOT = 12;
    static final int FEET_SLOT = 36, LEGS_SLOT = 37, CHEST_SLOT = 38, HEAD_SLOT = 39;

    private StarterKit() {}

    private static Map<Integer, StarterSlot> createSlots() {
        final String allClasses = "\uE21E\uF27A\uE200" + SORCERER + KNIGHT + "\uE221";

        Map<Integer, StarterSlot> slots = new LinkedHashMap<>();
        slots.put(NECK_SLOT, new AccessorySlot("Neck", "necklace", "neck"));
        slots.put(EARRING_SLOT, new AccessorySlot("Earring", "earring", "earrings"));
        slots.put(BELT_SLOT, new AccessorySlot("Belt", "belt", "belts"));
        slots.put(RING_SLOT, new AccessorySlot("Ring", "ring", "rings"));
        slots.put(SWORD_SLOT, new StarterSlot(rustySword()));
        slots.put(COMPASS_SLOT, new CompassSlot(middleCompass()));
        slots.put(HEAD_SLOT, new LockedSlot(ravenHat()));
        slots.put(CHEST_SLOT, armor(Material.LEATHER_CHESTPLATE, "Tunic", "chestplate/tunic",
                EquipmentSlotGroup.CHEST, 5, "\uE202", KNIGHT + SORCERER));
        slots.put(LEGS_SLOT, armor(Material.LEATHER_LEGGINGS, "Reinforced Pants", "leggings/reinforced_pants",
                EquipmentSlotGroup.LEGS, 9, "\uE212", KNIGHT));
        slots.put(FEET_SLOT, armor(Material.LEATHER_BOOTS, "Old Boots", "boots/old_boots",
                EquipmentSlotGroup.FEET, 1, "\uE209", allClasses));
        return slots;
    }

    public static void give(Player player, World world) {
        var inventory = player.getInventory();
        // Remove old placeholders that were moved before the slots were locked.
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (item == null || item.getType() != Material.WHITE_STAINED_GLASS_PANE) continue;
            StarterSlot slot = SLOTS.get(i);
            if ((slot == null || !slot.matches(item)) && isLockedItem(item)) inventory.setItem(i, null);
        }
        SLOTS.forEach((index, slot) -> slot.place(player, index, world));
    }

    static LockedSlot lockedSlot(int index) {
        return SLOTS.get(index) instanceof LockedSlot slot ? slot : null;
    }

    static boolean isLockedItem(ItemStack item) {
        return item != null && !item.isEmpty()
                && SLOTS.values().stream().anyMatch(slot -> slot instanceof LockedSlot && slot.matches(item));
    }

    public static boolean contains(ItemStack item) {
        return SLOTS.values().stream().anyMatch(slot -> slot.matches(item));
    }

    private static ItemStack rustySword() {
        final int damage = 25;
        final double attackSpeed = 1.7;
        final double baseDamage = 1.0, baseSpeed = 4.0;
        ItemStack sword = common(Material.STICK, "Rusty Sword", "weapons/swords/rusty/rusty_sword");
        sword.setData(LORE, ItemLore.lore(List.of(
                tags(COMMON + "\uE21A"), Component.empty(),
                stat("\uE22F", damage, "Damage"), stat("\uE233", attackSpeed, "Attack Speed"),
                Component.empty(), tags(KNIGHT))));
        sword.setData(ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.itemAttributes()
                .addModifier(Attribute.ATTACK_DAMAGE, modifier("rusty_sword_damage",
                        (double) damage / Health.HEALTH_SCALE - baseDamage, EquipmentSlotGroup.MAINHAND))
                .addModifier(Attribute.ATTACK_SPEED, modifier("rusty_sword_speed",
                        attackSpeed - baseSpeed, EquipmentSlotGroup.MAINHAND)));
        return sword;
    }

    private static ItemStack ravenHat() {
        ItemStack hat = ItemStack.of(Material.PAPER);
        hat.setData(ITEM_NAME, Component.text("Raven Hat", TextColor.color(0xFF7700)));
        hat.setData(ITEM_MODEL, pack("item/cosmetics/helmets/rewards/playtest/raven/raven_hat"));
        hat.setData(CUSTOM_MODEL_DATA, CustomModelData.customModelData().addString("LEGENDARY"));
        hat.setData(TOOLTIP_STYLE, pack("legendary"));
        hat.setData(LORE, ItemLore.lore(List.of(tags("\uE211\uE20F\uF280"))));
        hat.setData(MAX_STACK_SIZE, 1);
        hat.setData(EQUIPPABLE, Equippable.equippable(EquipmentSlot.HEAD).damageOnHurt(false));
        return hat;
    }

    private static StarterSlot armor(Material material, String name, String model,
                                     EquipmentSlotGroup slot, int defense, String type, String classes) {
        String asset = slot == EquipmentSlotGroup.FEET ? "starter" : "knight_starter";
        ItemStack armor = common(material, name, "armor/starter/" + model);
        armor.setData(LORE, ItemLore.lore(List.of(
                tags(COMMON + type), Component.empty(), stat("\uE231", defense, "Defense"),
                Component.empty(), tags(classes))));
        armor.setData(EQUIPPABLE, armor.getData(EQUIPPABLE).toBuilder().assetId(pack(asset)).damageOnHurt(false));
        armor.setData(ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.itemAttributes()
                .addModifier(Attribute.ARMOR, modifier(model, defense, slot)));
        return new StarterSlot(armor);
    }

    private static ItemStack common(Material material, String name, String model) {
        ItemStack item = ItemStack.of(material);
        item.setData(ITEM_NAME, Component.text(name, WHITE));
        item.setData(ITEM_MODEL, pack("item/" + model));
        item.setData(MAX_STACK_SIZE, 1);
        item.setData(CUSTOM_MODEL_DATA, CustomModelData.customModelData().addString("COMMON"));
        item.setData(TOOLTIP_STYLE, pack("common"));
        item.setData(TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().addHiddenComponents(ATTRIBUTE_MODIFIERS));
        return item;
    }

    private static AttributeModifier modifier(String id, double value, EquipmentSlotGroup slot) {
        return new AttributeModifier(new NamespacedKey("ravengard", id), value, AttributeModifier.Operation.ADD_NUMBER, slot);
    }

    private static ItemStack middleCompass() {
        ItemStack compass = ItemStack.of(Material.COMPASS);
        // A lodestone target overrides ITEM_NAME on the client.
        compass.setData(CUSTOM_NAME, line("Middle Compass", RED));
        compass.setData(LORE, ItemLore.lore(List.of(line("Targets the middle of the map.", GRAY))));
        compass.setData(ENCHANTMENT_GLINT_OVERRIDE, false);
        compass.setData(MAX_STACK_SIZE, 1);
        return compass;
    }

    private static Component stat(String icon, Number value, String name) {
        return Component.text().decoration(TextDecoration.ITALIC, false)
                .append(Component.text(icon, GREEN).font(FONT))
                .append(Component.text(" " + value, GREEN))
                .append(Component.text(" " + name, WHITE)).build();
    }

    private static Component tags(String glyphs) {
        return line(glyphs, WHITE).font(FONT).shadowColor(ShadowColor.none());
    }

    private static Component line(String text, TextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    private static Key pack(String path) {
        return Key.key("hypixel_ravengard", path);
    }
}
