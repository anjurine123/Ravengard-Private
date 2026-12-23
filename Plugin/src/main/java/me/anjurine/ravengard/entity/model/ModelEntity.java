package me.anjurine.ravengard.entity.model;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.animation.AnimatedEntity;
import me.anjurine.ravengard.management.item.ItemDefinition;
import net.kyori.adventure.key.Key;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL;

public abstract class ModelEntity extends AnimatedEntity {
    private final String model;
    private final Location origin;
    private final Quaternionf facing;
    private final List<ModelPart> parts = new ArrayList<>();

    protected ModelEntity(EntityManager manager, Location feet, String model, double originHeight) {
        super(manager, feet);
        this.model = model;
        origin = feet.clone().add(0, originHeight, 0);
        origin.setRotation(0, 0);
        facing = new Quaternionf().rotationY((float) Math.toRadians(-feet.getYaw()));
    }

    protected final ModelPart part(String name, ModelPart parent, float x, float y, float z) {
        ItemStack item = ItemStack.of(Material.LEATHER_BOOTS);
        item.setData(ITEM_MODEL, Key.key(ItemDefinition.PACK, "entity/" + model + "/" + name));
        ItemDisplay display = spawn(origin, ItemDisplay.class, entity -> {
            entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.HEAD);
            entity.setInterpolationDuration(1);
            entity.setViewRange(4096f);
            entity.setGlowColorOverride(Color.WHITE);
            entity.setGravity(false);
            entity.setInvulnerable(true);
        });
        ModelPart part = new ModelPart(display, item, parent, new Vector3f(x, y, z));
        part.tint(Color.WHITE);
        part.apply(facing);
        parts.add(part);
        return part;
    }

    protected final void applyPose() {
        // Parents are registered before their children, so each pivot follows this frame's parent pose.
        for (ModelPart part : parts) part.apply(facing);
    }

    protected final void tint(Color color) {
        for (ModelPart part : parts) part.tint(color);
    }
}
