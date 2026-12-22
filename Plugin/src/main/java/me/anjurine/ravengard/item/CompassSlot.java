package me.anjurine.ravengard.item;

import io.papermc.paper.datacomponent.item.LodestoneTracker;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;

import java.util.Set;

import static io.papermc.paper.datacomponent.DataComponentTypes.*;
import static net.kyori.adventure.text.format.NamedTextColor.RED;

final class CompassSlot extends LockedSlot {
    CompassSlot(ItemStack template) {
        super(template);
    }

    @Override
    ItemStack create(World world) {
        ItemStack compass = super.create(world);
        Location center = new Location(world, 0, world.getSeaLevel(), 0);
        compass.setData(LODESTONE_TRACKER, LodestoneTracker.lodestoneTracker(center, false));
        return compass;
    }

    @Override
    boolean matches(ItemStack item) {
        if (item == null || item.getType() != Material.COMPASS) return false;
        // Upgrade existing kit compasses that only had ITEM_NAME.
        if (!item.hasData(CUSTOM_NAME) && Component.text("Middle Compass", RED).equals(item.getData(ITEM_NAME))) {
            return template.matchesWithoutData(item, Set.of(LODESTONE_TRACKER, ITEM_NAME, CUSTOM_NAME));
        }
        return template.matchesWithoutData(item, Set.of(LODESTONE_TRACKER));
    }
}
