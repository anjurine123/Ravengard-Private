package me.anjurine.ravengard.entity.prop.door;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.prop.AnimatedProp;
import me.anjurine.ravengard.entity.prop.PropDisplay;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.util.Ticks;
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

    private final DoorModel model;
    private final float orientation;
    private final double cos;
    private final double sin;
    private ItemDisplay leftLeaf;
    private ItemDisplay rightLeaf;
    private ItemDisplay top;
    private final List<BossBar> spacers = new ArrayList<>();
    private BossBar progressBar;
    private Player operator;
    private int elapsed;
    private boolean open;

    private Door(EntityManager manager, DoorModel model, Location anchor, float orientation) {
        super(manager, anchor, cells(model, anchor, orientation));
        this.model = model;
        this.orientation = orientation;
        this.cos = Math.cos(Math.toRadians(orientation));
        this.sin = Math.sin(Math.toRadians(orientation));
    }

    public static Door place(EntityManager manager, DoorModel model, Location block, float yaw) {
        return manager.register(at(manager, model, block, yaw, false));
    }

    static Door at(EntityManager manager, DoorModel model, Location block, float yaw, boolean open) {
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
        Door door = new Door(manager, model, anchor, orientation);
        door.open = open;
        return door;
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

    boolean chunksReady() {
        List<Location> locations = hitboxLocations(false);
        locations.addAll(hitboxLocations(true));
        locations.add(displayLocation(0, -1));
        locations.add(displayLocation(0, 1));
        locations.add(displayLocation(0, -0.5));
        for (Location location : locations) {
            if (!world().isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)
                    || !location.getChunk().isEntitiesLoaded()) return false;
        }
        return true;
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
        if (operator != null || isAnimating() || !withinInteractionRange(player)) return;
        operator = player;
        elapsed = 0;
        playSound("interact");

        // The cast shader keeps the vanilla title offset: row three is 3 + 2 * 19 - 26 = 15px below center.
        final int rowsAbove = 2;
        int occupied = 0;
        for (BossBar ignored : player.activeBossBars()) occupied++;
        for (int row = occupied; row < rowsAbove; row++) {
            BossBar spacer = BossBar.bossBar(Component.empty(), 0f, BossBar.Color.WHITE, BossBar.Overlay.PROGRESS);
            spacers.add(spacer);
            player.showBossBar(spacer);
        }

        final TextColor castText = TextColor.color(0xFEFD02);
        // The shader draws its own shadow; vanilla's would stay at the original BossBar position.
        Component title = Component.text(open ? "Closing..." : "Opening...", castText)
                .shadowColor(ShadowColor.none());
        progressBar = BossBar.bossBar(title, 0f, BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);
        player.showBossBar(progressBar);
    }

    double cancelDistance = 3.0;
    int castTick = 2 * Ticks.TICKS_PER_SECOND;

    @Override
    public void tick() {
        super.tick();
        if (operator == null) return;
        Location operatorLocation = operator.getLocation();
        double cancelDistanceSquared = cancelDistance * cancelDistance;
        if (!operator.isOnline() || operator.isDead() || operator.getWorld() != world()
                || operatorLocation.distanceSquared(anchor()) > cancelDistanceSquared) {
            finishProgress();
            return;
        }
        progressBar.progress((float) ++elapsed / castTick);
        if (elapsed < castTick) return;

        finishProgress();
        open = !open;
        if (open) {
            barrier().setEnabled(false);
            playSound("open");
        } else {
            playSound("close");
        }
        updateHitboxes();
        applyPose(open);
        play(new SwingAnimation(this, model.animationTicks()));
    }

    private boolean withinInteractionRange(Player player) {
        return player.getWorld() == world()
                && player.getLocation().distanceSquared(anchor()) <= cancelDistance * cancelDistance;
    }

    private void finishProgress() {
        if (operator == null) return;
        operator.hideBossBar(progressBar);
        spacers.forEach(operator::hideBossBar);
        spacers.clear();
        operator = null;
        progressBar = null;
    }

    private void applyPose(boolean opening) {
        float angle = opening ? 90f : 0f;
        setLeafRotation(leftLeaf, -angle);
        setLeafRotation(rightLeaf, angle);
    }

    void animationFinished() {
        if (!open) barrier().setEnabled(true);
    }

    @Override
    protected void destroy() {
        finishProgress();
        super.destroy();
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
