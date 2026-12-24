package me.anjurine.ravengard.entity.model;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.animation.AnimationClip;
import me.anjurine.ravengard.entity.animation.AnimatedEntity;
import me.anjurine.ravengard.entity.animation.EntityAnimation;
import me.anjurine.ravengard.entity.animation.SampledAnimation;
import me.anjurine.ravengard.management.item.ItemDefinition;
import net.kyori.adventure.key.Key;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL;

public abstract class ModelEntity extends AnimatedEntity {
    private final String model;
    private final ModelDefinition definition;
    private final double yawOffset;
    private final Location origin;
    private final Quaternionf facing;
    private final Vector3f offset = new Vector3f();
    private final List<ModelPart> parts = new ArrayList<>();
    private final Map<String, ModelPart> partsByName = new HashMap<>();

    protected ModelEntity(EntityManager manager, Location feet, String modelId) {
        this(manager, feet, ModelRegistry.get(modelId));
    }

    private ModelEntity(EntityManager manager, Location feet, ModelDefinition definition) {
        this(manager, feet, definition.id(), definition.originHeight(), definition);
    }

    protected ModelEntity(EntityManager manager, Location feet, String model, double originHeight) {
        this(manager, feet, model, originHeight, null);
    }

    private ModelEntity(EntityManager manager, Location feet, String model, double originHeight,
                        ModelDefinition definition) {
        super(manager, feet);
        this.model = model;
        this.definition = definition;
        yawOffset = definition == null ? 0 : definition.yawOffset();
        origin = feet.clone().add(0, originHeight, 0);
        origin.setRotation(0, 0);
        facing = new Quaternionf().rotationY((float) Math.toRadians(-(feet.getYaw() + yawOffset)));
    }

    protected final void createModel() {
        if (definition == null) throw new IllegalStateException("No model definition for " + model);
        if (!parts.isEmpty()) throw new IllegalStateException("Model parts already created for " + model);
        for (ModelDefinition.Part part : definition.parts()) {
            ModelPart parent = part.parent() == null ? null : partsByName.get(part.parent());
            if (part.parent() != null && parent == null) {
                throw new IllegalStateException("Unknown parent " + part.parent() + " for " + part.name());
            }
            part(part.name(), parent, part.x(), part.y(), part.z());
        }
    }

    protected final ModelPart part(String name, ModelPart parent, float x, float y, float z) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Empty model part name");
        if (partsByName.containsKey(name)) throw new IllegalArgumentException("Duplicate model part: " + name);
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
        part.apply(facing, offset);
        parts.add(part);
        partsByName.put(name, part);
        return part;
    }

    protected final ModelPart part(String name) {
        ModelPart part = partsByName.get(name);
        if (part == null) throw new IllegalArgumentException("Unknown model part: " + name);
        return part;
    }

    protected final EntityAnimation animation(AnimationClip clip) {
        return animation(clip, this::applyFrame);
    }

    protected final EntityAnimation animation(AnimationClip clip, int windupTicks, Runnable strike) {
        if (windupTicks < 0 || windupTicks >= clip.durationTicks()) {
            throw new IllegalArgumentException(clip.id() + ": hit frame outside animation: " + windupTicks);
        }
        return animation(clip, (sample, frame) -> {
            applyFrame(sample, frame);
            // playImmediately applies frame zero on the tick the attack starts.
            if (frame == windupTicks) strike.run();
        });
    }

    private EntityAnimation animation(AnimationClip clip, SampledAnimation.Pose pose) {
        for (String name : clip.parts()) {
            if (!partsByName.containsKey(name)) {
                throw new IllegalArgumentException("Animation " + clip.id() + " references unknown part: " + name);
            }
        }
        return new SampledAnimation(clip, pose);
    }

    protected final void applyFrame(AnimationClip clip, int frame) {
        List<String> names = clip.parts();
        for (int i = 0; i < names.size(); i++) {
            AnimationClip.Joint joint = clip.joint(frame, i);
            partsByName.get(names.get(i)).rotate(joint.pitch(), joint.yaw(), joint.roll());
        }
        applyPose();
    }

    protected final void face(float yaw) {
        if (anchor().getYaw() == yaw) return;
        setAnchorYaw(yaw);
        facing.rotationY((float) Math.toRadians(-(yaw + yawOffset)));
        applyPose();
    }

    protected final void applyPose() {
        // Parents are registered before their children, so each pivot follows this frame's parent pose.
        for (ModelPart part : parts) part.apply(facing, offset);
    }

    @Override
    protected void onTranslate(Vector delta) {
        super.onTranslate(delta);
        offset.add((float) delta.getX(), (float) delta.getY(), (float) delta.getZ());
        applyPose();
    }

    protected final void tint(Color color) {
        for (ModelPart part : parts) part.tint(color);
    }
}
