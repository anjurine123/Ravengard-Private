package me.anjurine.ravengard.entity.model;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.DyedItemColor;
import org.bukkit.Color;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ModelPart {
    private final ItemDisplay display;
    private ItemStack item;
    private final ModelPart parent;
    private final Vector3f pivot;
    private final Quaternionf local = new Quaternionf();
    private final Vector3f position = new Vector3f();
    private final Quaternionf rotation = new Quaternionf();

    ModelPart(ItemDisplay display, ItemStack item, ModelPart parent, Vector3f pivot) {
        this.display = display;
        this.item = item;
        this.parent = parent;
        this.pivot = pivot;
        // Ensure the display always has an item from the moment it exists, so a caller
        // that never calls tint() (which also applies the item) doesn't end up with an
        // ItemDisplay rendering nothing.
        display.setItemStack(item);
    }

    public void setItem(ItemStack item, ItemDisplay.ItemDisplayTransform transform) {
        this.item = item;
        display.setItemDisplayTransform(transform);
        display.setItemStack(item);
    }

    public void rotate(float pitch, float yaw, float roll) {
        local.rotationXYZ((float) Math.toRadians(pitch), (float) Math.toRadians(yaw), (float) Math.toRadians(roll));
    }

    void apply(Quaternionf facing) {
        Quaternionf base = parent == null ? facing : parent.rotation;
        base.transform(pivot, position);
        if (parent != null) position.add(parent.position);
        base.mul(local, rotation);
        display.setTransformation(new Transformation(position, rotation, new Vector3f(1f), new Quaternionf()));
        display.setInterpolationDelay(0);
    }

    void tint(Color color) {
        item.setData(DataComponentTypes.DYED_COLOR, DyedItemColor.dyedItemColor(color));
        display.setItemStack(item);
    }
}
