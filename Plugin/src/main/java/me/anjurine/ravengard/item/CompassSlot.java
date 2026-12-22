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

public final class CompassSlot extends LockedSlot {
    private final int targetX, targetZ;

    public CompassSlot(String id, ItemStack template, int targetX, int targetZ) {
        super(id, template);
        if (template.getType() != Material.COMPASS) throw new IllegalArgumentException("Expected compass material");
        this.targetX = targetX;
        this.targetZ = targetZ;
    }

    @Override
    public ItemStack create(World world) {
        ItemStack compass = super.create(world);
        Location center = new Location(world, targetX, world.getSeaLevel(), targetZ);
        compass.setData(LODESTONE_TRACKER, LodestoneTracker.lodestoneTracker(center, false));
        return compass;
    }

    @Override
    public boolean matchesLegacy(ItemStack item) {
        if (item.getType() != Material.COMPASS) return false;
        // Upgrade existing kit compasses that only had ITEM_NAME.
        if (!item.hasData(CUSTOM_NAME) && Component.text("Middle Compass", RED).equals(item.getData(ITEM_NAME))) {
            return getTemplate().matchesWithoutData(item, Set.of(LODESTONE_TRACKER, ITEM_NAME, CUSTOM_NAME));
        }
        return getTemplate().matchesWithoutData(item, Set.of(LODESTONE_TRACKER));
    }
}
