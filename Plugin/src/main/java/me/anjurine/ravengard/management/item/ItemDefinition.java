package me.anjurine.ravengard.management.item;

import io.papermc.paper.datacomponent.item.BlocksAttacks;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import io.papermc.paper.datacomponent.item.ItemLore;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import io.papermc.paper.datacomponent.item.blocksattacks.DamageReduction;
import io.papermc.paper.datacomponent.item.blocksattacks.ItemDamageFunction;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.keys.tags.DamageTypeTagKeys;
import me.anjurine.ravengard.management.status.Health;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static io.papermc.paper.datacomponent.DataComponentTypes.*;
import static net.kyori.adventure.text.format.NamedTextColor.*;

public record ItemDefinition(String material, String name, String color, boolean customName, String model,
                      String rarity, List<String> tags, List<String> classes, List<String> lore, String loreColor,
                      Integer value, Integer damage, Double attackSpeed, Boolean blockable, Integer defense, String modifierId,
                      String equipment, String asset, String swingSound) {
    public static final String PACK = "hypixel_ravengard";
    private static final Key FONT = Key.key(PACK, "ravengard");

    public ItemStack build(String id, Map<String, String> badges) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Missing name");
        if (material == null) throw new IllegalArgumentException("Missing material");
        if (swingSound != null && swingSound.isBlank()) throw new IllegalArgumentException("Invalid swingSound");
        Material base = Material.matchMaterial(material);
        if (base == null || !base.isItem() || base.isAir()) throw new IllegalArgumentException("Invalid material: " + material);

        ItemStack item = ItemStack.of(base);
        item.setData(MAX_STACK_SIZE, 1);
        TextColor tint = color(color, WHITE);
        if (customName) {
            // A lodestone target overrides ITEM_NAME on the client.
            item.setData(CUSTOM_NAME, line(name, tint));
            item.setData(ENCHANTMENT_GLINT_OVERRIDE, false);
        } else {
            item.setData(ITEM_NAME, Component.text(name, tint));
        }
        if (model != null) item.setData(ITEM_MODEL, Key.key(PACK, model));
        if (rarity != null) {
            item.setData(CUSTOM_MODEL_DATA, CustomModelData.customModelData().addString(rarity));
            item.setData(TOOLTIP_STYLE, Key.key(PACK, rarity.toLowerCase(Locale.ROOT)));
        }
        if (equipment != null) {
            EquipmentSlot position = EquipmentSlot.valueOf(equipment);
            Equippable original = item.getData(EQUIPPABLE);
            var wearable = original != null && original.slot() == position
                    ? original.toBuilder() : Equippable.equippable(position);
            if (asset != null) wearable.assetId(Key.key(PACK, asset));
            item.setData(EQUIPPABLE, wearable.damageOnHurt(false));
        } else if (asset != null || defense != null) {
            throw new IllegalArgumentException("Missing equipment for asset or defense");
        }

        List<Component> lines = new ArrayList<>();
        List<String> header = new ArrayList<>();
        if (rarity != null) header.add(rarity);
        if (tags != null) header.addAll(tags);
        if (!header.isEmpty()) lines.add(badges(header, badges));
        if (lore != null && !lore.isEmpty()) {
            if (!lines.isEmpty()) lines.add(Component.empty());
            TextColor textColor = color(loreColor, GRAY);
            for (String text : lore) lines.add(line(text, textColor));
        }
        if (damage != null || attackSpeed != null || defense != null) {
            if (!lines.isEmpty()) lines.add(Component.empty());
            applyStats(item, modifierId == null ? id : modifierId, lines);
        }
        if (blockable != null) {
            if (blockable) applyBlocking(item);
            else item.unsetData(BLOCKS_ATTACKS);
        }
        if (classes != null && !classes.isEmpty()) {
            if (!lines.isEmpty()) lines.add(Component.empty());
            lines.add(badges(classes, badges));
        }
        if (value != null) {
            if (value <= 0) throw new IllegalArgumentException("Value must be positive");
            if (!lines.isEmpty()) lines.add(Component.empty());
            final TextColor gold = TextColor.color(0xFFCE47);
            lines.add(line("\uD83D\uDC51", WHITE).append(Component.text(value + (value == 1 ? " Crown" : " Crowns"), gold)));
        }
        if (!lines.isEmpty()) item.setData(LORE, ItemLore.lore(lines));

        return item;
    }

    private void applyStats(ItemStack item, String id, List<Component> lines) {
        var attributes = ItemAttributeModifiers.itemAttributes();
        if (damage != null) {
            final double baseDamage = 1.0;
            lines.add(stat("\uE22F", damage, "Damage"));
            attributes.addModifier(Attribute.ATTACK_DAMAGE, modifier(id + "_damage",
                    damage.doubleValue() / Health.HEALTH_SCALE - baseDamage, EquipmentSlotGroup.MAINHAND));
        }
        if (attackSpeed != null) {
            final double baseSpeed = 4.0;
            lines.add(stat("\uE233", attackSpeed, "Attack Speed"));
            attributes.addModifier(Attribute.ATTACK_SPEED, modifier(id + "_speed",
                    attackSpeed - baseSpeed, EquipmentSlotGroup.MAINHAND));
        }
        if (defense != null) {
            EquipmentSlotGroup group = switch (equipment) {
                case "HEAD" -> EquipmentSlotGroup.HEAD;
                case "CHEST" -> EquipmentSlotGroup.CHEST;
                case "LEGS" -> EquipmentSlotGroup.LEGS;
                case "FEET" -> EquipmentSlotGroup.FEET;
                default -> throw new IllegalArgumentException("Invalid armor slot: " + equipment);
            };
            lines.add(stat("\uE231", defense, "Defense"));
            attributes.addModifier(Attribute.ARMOR, modifier(id, defense, group));
        }
        item.setData(ATTRIBUTE_MODIFIERS, attributes);
        item.setData(TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().addHiddenComponents(ATTRIBUTE_MODIFIERS));
    }

    private static void applyBlocking(ItemStack item) {
        final float blockDelaySeconds = 0.25f;
        final float horizontalBlockingAngle = 90f;
        final float blockedFraction = 0.5f;
        final float itemDamageThreshold = 3f;
        var bypassedBy = RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.DAMAGE_TYPE)
                .getTag(DamageTypeTagKeys.BYPASSES_SHIELD);
        if (bypassedBy == null) throw new IllegalStateException("Missing damage type tag: bypasses_shield");
        item.setData(BLOCKS_ATTACKS, BlocksAttacks.blocksAttacks()
                .blockDelaySeconds(blockDelaySeconds)
                .addDamageReduction(DamageReduction.damageReduction()
                        .horizontalBlockingAngle(horizontalBlockingAngle)
                        .base(blockedFraction)
                        .factor(0f)
                        .build())
                .itemDamage(ItemDamageFunction.itemDamageFunction()
                        .threshold(itemDamageThreshold)
                        .base(0f)
                        .factor(0f)
                        .build())
                .bypassedBy(bypassedBy)
                .blockSound(Key.key(PACK, "feature.combat.block"))
                .build());
    }

    private static AttributeModifier modifier(String id, double value, EquipmentSlotGroup slot) {
        return new AttributeModifier(new NamespacedKey("ravengard", id), value, AttributeModifier.Operation.ADD_NUMBER, slot);
    }

    private static Component stat(String icon, Number value, String name) {
        return Component.text().decoration(TextDecoration.ITALIC, false)
                .append(Component.text(icon, GREEN).font(FONT))
                .append(Component.text(" " + value, GREEN))
                .append(Component.text(" " + name, WHITE)).build();
    }

    private static Component badges(List<String> names, Map<String, String> badges) {
        StringBuilder glyphs = new StringBuilder();
        for (String name : names) {
            String glyph = badges.get(name);
            if (glyph == null) throw new IllegalArgumentException("Unknown badge: " + name);
            glyphs.append(glyph);
        }
        return line(glyphs.toString(), WHITE).font(FONT).shadowColor(ShadowColor.none());
    }

    private static TextColor color(String hex, TextColor fallback) {
        if (hex == null) return fallback;
        TextColor color = TextColor.fromHexString(hex);
        if (color == null) throw new IllegalArgumentException("Invalid color: " + hex);
        return color;
    }

    private static Component line(String text, TextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }
}
