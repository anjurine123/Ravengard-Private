package me.anjurine.ravengard.entity.prop.door;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.prop.AnimatedProp;
import me.anjurine.ravengard.entity.prop.PropDisplay;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.BlockVector;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public final class Door extends AnimatedProp {
    private static final String SOUND_PREFIX = "hypixel_ravengard:feature.door.";
    private static final float OPEN_ANGLE = 90f;

    private final DoorModel model;
    private final float orientation;
    private final double cos;
    private final double sin;
    private ItemDisplay leftLeaf;
    private ItemDisplay rightLeaf;
    private ItemDisplay top;
    private boolean open;

    private Door(EntityManager manager, DoorModel model, Location anchor, float orientation) {
        super(manager, anchor, cells(model, anchor, orientation));
        this.model = model;
        this.orientation = orientation;
        this.cos = Math.cos(Math.toRadians(orientation));
        this.sin = Math.sin(Math.toRadians(orientation));
    }

    public static Door place(EntityManager manager, DoorModel model, Location block, float yaw) {
        float facing = snapYaw(yaw);
        float orientation = snapYaw(90f - facing);
        double radians = Math.toRadians(orientation);
        double widthX = Math.sin(radians);
        double widthZ = Math.cos(radians);
        Location anchor = new Location(block.getWorld(),
                block.getBlockX() + 0.5 + widthX * 0.5,
                block.getBlockY(),
                block.getBlockZ() + 0.5 + widthZ * 0.5,
                facing, 0f);
        return manager.register(new Door(manager, model, anchor, orientation));
    }

    public boolean isOpen() {
        return open;
    }

    @Override
    public float interactionWidth() {
        return model.interactionWidth();
    }

    @Override
    public float interactionHeight() {
        return model.interactionHeight();
    }

    @Override
    protected List<Location> interactionLocations() {
        return hitboxLocations(open);
    }

    @Override
    protected void createContents() {
        float leftYaw = 90f - orientation;
        leftLeaf = spawn(displayLocation(0, -1), ItemDisplay.class,
                entity -> configureLeaf(entity, leftYaw));
        rightLeaf = spawn(displayLocation(0, 1), ItemDisplay.class,
                entity -> configureLeaf(entity, -90f - orientation));
        top = spawn(displayLocation(0, -0.5), ItemDisplay.class,
                entity -> configureTop(entity, 270f - orientation));
        applyPose(open);
        barrier().setEnabled(!open);
    }

    @Override
    public void onInteract(Player player, EquipmentSlot hand) {
        playSound("interact");
        if (isAnimating()) return;

        open = !open;
        if (open) {
            barrier().setEnabled(false);
            playSound("open");
        } else {
            playSound("close");
        }
        updateHitboxes();
        play(new SwingAnimation(this, open, model.animationTicks()));
    }

    void applyPose(boolean opening) {
        float angle = opening ? OPEN_ANGLE : 0f;
        setLeafRotation(leftLeaf, -angle);
        setLeafRotation(rightLeaf, angle);
    }

    void animationFinished() {
        if (!open) barrier().setEnabled(true);
    }

    private void configureLeaf(ItemDisplay display, float yaw) {
        PropDisplay.configure(display, model.leafModel());
        display.setRotation(yaw, 0f);
        display.setDisplayWidth(0f);
        display.setDisplayHeight(0f);
        display.setViewRange(model.leafViewRange());
        display.setInterpolationDuration(model.animationTicks());
        display.setInterpolationDelay(0);
        display.setTeleportDuration(model.animationTicks());
    }

    private void configureTop(ItemDisplay display, float yaw) {
        PropDisplay.configure(display, model.topModel());
        display.setRotation(yaw, 0f);
        display.setDisplayWidth(0f);
        display.setDisplayHeight(0f);
        display.setViewRange(model.topViewRange());
        display.setInterpolationDuration(0);
        display.setTeleportDuration(0);
    }

    private void setLeafRotation(ItemDisplay display, float angle) {
        Quaternionf rotation = new Quaternionf().rotationY((float) Math.toRadians(angle));
        display.setTransformation(new Transformation(
                new Vector3f(), rotation, new Vector3f(1f, 1f, 1f), new Quaternionf()));
        display.setInterpolationDuration(model.animationTicks());
        // Forced delay update restarts the client-side transformation interpolation timeline.
        display.setInterpolationDelay(0);
    }

    private void updateHitboxes() {
        List<Location> locations = hitboxLocations(open);
        List<Interaction> interactions = hitboxes();
        for (int i = 0; i < interactions.size() && i < locations.size(); i++) {
            interactions.get(i).teleport(locations.get(i));
        }
    }

    private List<Location> hitboxLocations(boolean openState) {
        List<Location> locations = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) {
            double localX = openState ? -0.5 : 0;
            double localZ = side * (openState ? 1.0 : 0.5);
            double[] offset = rotate(localX, localZ);
            locations.add(new Location(anchor().getWorld(),
                    anchor().getX() + offset[0], anchor().getY(), anchor().getZ() + offset[1]));
        }
        return locations;
    }

    private Location displayLocation(double localX, double localZ) {
        double[] offset = rotate(localX, localZ);
        return new Location(anchor().getWorld(),
                anchor().getX() + offset[0],
                anchor().getY() + model.displayHeight(),
                anchor().getZ() + offset[1]);
    }

    private double[] rotate(double localX, double localZ) {
        return new double[]{
                localX * cos + localZ * sin,
                -localX * sin + localZ * cos
        };
    }

    private void playSound(String key) {
        anchor().getWorld().playSound(anchor(), SOUND_PREFIX + key, SoundCategory.BLOCKS, 1f, 1f);
    }

    private static float snapYaw(float yaw) {
        return Math.floorMod(Math.round(yaw / 90f) * 90, 360);
    }

    private static List<BlockVector> cells(DoorModel model, Location anchor, float orientation) {
        List<BlockVector> cells = new ArrayList<>();
        double radians = Math.toRadians(orientation);
        double widthX = Math.sin(radians);
        double widthZ = Math.cos(radians);
        int baseY = (int) Math.floor(anchor.getY());
        for (int side = -1; side <= 1; side += 2) {
            int blockX = (int) Math.floor(anchor.getX() + widthX * 0.5 * side);
            int blockZ = (int) Math.floor(anchor.getZ() + widthZ * 0.5 * side);
            for (int y = 0; y < model.height(); y++) {
                cells.add(new BlockVector(blockX, baseY + y, blockZ));
            }
        }
        return cells;
    }
}
