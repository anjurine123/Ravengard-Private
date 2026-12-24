package me.anjurine.ravengard.entity.monster;

import me.anjurine.ravengard.entity.CombatEntity;
import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.animation.AnimationClip;
import me.anjurine.ravengard.entity.animation.EntityAnimation;
import me.anjurine.ravengard.management.status.Health;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.util.concurrent.ThreadLocalRandom;

public abstract class MonsterEntity extends CombatEntity {
    private static final double GRAVITY = 0.08;
    private static final double VERTICAL_DRAG = 0.98;
    private static final double AIR_DRAG = 0.91;
    private static final double GROUND_DRAG = 0.91;

    private static final double DAMAGE_KNOCKBACK = 0.4;
    private static final double EXTRA_KNOCKBACK = 0.5;

    private static final double EPSILON = 1.0E-7;
    private static final double MIN_VELOCITY = 1.0E-4;
    private static final int GROUND_SCAN_DEPTH = 64;
    private static final double STEP_HEIGHT = 0.6;

    private final Vector velocity = new Vector();
    private boolean onGround;
    private MonsterBrain brain;
    private EntityAnimation attack;

    protected record Attack(AnimationClip clip, int windupTicks, double damage) {}

    protected abstract Attack chooseAttack();

    protected void playAttackSound(Attack attack) {}

    protected double meleeReach() {
        return 2.4;
    }

    protected double attackStartRange() {
        return 1.7;
    }

    protected MonsterEntity(EntityManager manager, Location feet, String model, double originHeight, double maxHealth) {
        super(manager, feet, model, originHeight, maxHealth);
        if (!Double.isFinite(maxHealth)) throw new IllegalArgumentException("Monster health must be finite");
    }

    protected MonsterEntity(EntityManager manager, Location feet, String modelId, double maxHealth) {
        super(manager, feet, modelId, maxHealth);
        if (!Double.isFinite(maxHealth)) throw new IllegalArgumentException("Monster health must be finite");
    }

    @Override
    protected void onDamaged(Player attacker, double damage) {
        if (isDead()) return;
        brain().retaliate(attacker);
        playHurtSound();
        applyKnockback(attacker);
    }

    @Override
    protected void onDeath(Player killer) {
        velocity.zero();
        stopAnimation();
        attack = null;
        brain = null;
        playDeathSound();
    }

    private MonsterBrain brain() {
        if (brain == null) brain = new MonsterBrain(this);
        return brain;
    }

    final boolean isAttacking() {
        return attack != null;
    }

    final void beginAttack(Player target) {
        if (isAttacking()) return;
        Attack selected = chooseAttack();
        attack = animation(selected.clip(), selected.windupTicks(), () -> {
            if (isAlive() && !isDead()) {
                if (brain.canHit(target)) strike(target, selected.damage());
                playAttackSound(selected);
            }
        });
        playImmediately(attack);
    }

    private void strike(Player target, double damage) {
        // Attribute the hit to the registered Interaction, including on peaceful adventure maps.
        DamageSource source = DamageSource.builder(DamageType.MOB_ATTACK)
                .withDirectEntity(hitbox()).withCausingEntity(hitbox()).build();
        target.damage(damage / Health.HEALTH_SCALE, source);
    }

    @Override
    public void tick() {
        // Keep the final recovery frame visible until the next tick.
        if (!isPlaying(attack)) attack = null;
        super.tick();
        if (!isAlive() || isDead()) return;
        MonsterBrain ai = brain();
        ai.step(onGround);
        face(ai.getYRot());
        if (isWalking()) {
            double yaw = Math.toRadians(ai.getYRot());
            double acceleration = onGround ? ai.zza * ai.getSpeed() : ai.zza * 0.02;
            velocity.setX(velocity.getX() - Math.sin(yaw) * acceleration);
            velocity.setZ(velocity.getZ() + Math.cos(yaw) * acceleration);
            if (onGround && ai.isJumping()) velocity.setY(0.42 + GRAVITY);
        }
        if (onGround && velocity.isZero()) return;
        tickMovement();
    }

    @Override
    protected void onTranslate(Vector delta) {
        super.onTranslate(delta);
        if (brain != null) {
            Location feet = anchor();
            brain.setPos(feet.getX(), feet.getY(), feet.getZ());
        }
    }

    protected final boolean isWalking() {
        return brain != null && brain.zza > 0 && !isAttacking();
    }

    private void applyKnockback(Player attacker) {
        Location feet = anchor();
        Location attackerLocation = attacker.getLocation();

        Vector towardAttacker = attackerLocation.toVector().subtract(feet.toVector());
        towardAttacker.setY(0);
        if (towardAttacker.lengthSquared() < 1.0E-4) {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            towardAttacker = new Vector(
                    (random.nextDouble() - random.nextDouble()) * 0.01,
                    0,
                    (random.nextDouble() - random.nextDouble()) * 0.01);
            if (towardAttacker.lengthSquared() < 1.0E-4) towardAttacker = new Vector(0, 0, 0.01);
        }
        knockback(DAMAGE_KNOCKBACK, towardAttacker);

        ItemStack weapon = attacker.getInventory().getItemInMainHand();
        int extraLevel = weapon.getEnchantmentLevel(Enchantment.KNOCKBACK);
//        final float SPRINT_KNOCKBACK_COOLDOWN = 0.848f;
//        if (attacker.isSprinting() && attacker.getAttackCooldown() >= SPRINT_KNOCKBACK_COOLDOWN) {
//            extraLevel++;
//            attacker.getWorld().playSound(attackerLocation, "entity.player.attack.knockback",
//                    SoundCategory.PLAYERS, 1f, 1f);
//        }
        if (extraLevel > 0) {
            double yaw = Math.toRadians(attackerLocation.getYaw());
            Vector lookOpposite = new Vector(Math.sin(yaw), 0, -Math.cos(yaw));
            knockback(EXTRA_KNOCKBACK * extraLevel, lookOpposite);
        }
    }

    private void knockback(double strength, Vector towardAttacker) {
        if (strength <= 0) return;
        Vector direction = towardAttacker.clone().setY(0);
        if (direction.lengthSquared() < 1.0E-8) return;
        direction.normalize().multiply(strength);
        velocity.setX(velocity.getX() / 2.0 - direction.getX());
        velocity.setZ(velocity.getZ() / 2.0 - direction.getZ());
        if (onGround) {
            velocity.setY(Math.min(0.4, velocity.getY() / 2.0 + strength));
        }
    }

    private void tickMovement() {
        Location current = anchor();
        World world = current.getWorld();
        double halfWidth = interactionWidth() / 2.0;
        double height = interactionHeight();

        velocity.setY(velocity.getY() - GRAVITY);

        double x = current.getX();
        double y = current.getY();
        double z = current.getZ();

        double[] unstuck = findUnstuckPosition(world, x, y, z, halfWidth, height);
        if (unstuck != null) {
            x = unstuck[0];
            y = unstuck[1];
            z = unstuck[2];
            velocity.setX(velocity.getX() * 0.25);
            velocity.setZ(velocity.getZ() * 0.25);
            onGround = true;
        }

        if (velocity.getX() != 0) {
            double nextX = x + velocity.getX();
            if (collides(world, nextX, y, z, halfWidth, height)) {
                double steppedY = stepHeight(world, nextX, y, z, halfWidth, height);
                if (Double.isNaN(steppedY)) {
                    velocity.setX(0);
                } else {
                    x = nextX;
                    y = steppedY;
                    velocity.setY(0);
                    onGround = true;
                }
            } else {
                x = nextX;
            }
        }
        if (velocity.getZ() != 0) {
            double nextZ = z + velocity.getZ();
            if (collides(world, x, y, nextZ, halfWidth, height)) {
                double steppedY = stepHeight(world, x, y, nextZ, halfWidth, height);
                if (Double.isNaN(steppedY)) {
                    velocity.setZ(0);
                } else {
                    z = nextZ;
                    y = steppedY;
                    velocity.setY(0);
                    onGround = true;
                }
            } else {
                z = nextZ;
            }
        }

        double support = groundHeight(world, x, y, z, halfWidth);
        double nextY = y + velocity.getY();
        if (!Double.isNaN(support) && nextY <= support + EPSILON) {
            y = support;
            velocity.setY(0);
            onGround = true;
        } else if (velocity.getY() > 0 && collides(world, x, nextY, z, halfWidth, height)) {
            velocity.setY(0);
        } else {
            y = nextY;
            onGround = false;
        }

        if (onGround) {
            Block below = world.getBlockAt((int) Math.floor(x), (int) Math.floor(y - 0.001), (int) Math.floor(z));
            double friction = below.getType().getSlipperiness() * GROUND_DRAG;
            velocity.setX(velocity.getX() * friction);
            velocity.setZ(velocity.getZ() * friction);
            velocity.setY(0);
            if (Math.abs(velocity.getX()) < MIN_VELOCITY && Math.abs(velocity.getZ()) < MIN_VELOCITY) {
                velocity.setX(0);
                velocity.setZ(0);
            }
        } else {
            velocity.setX(velocity.getX() * AIR_DRAG);
            velocity.setZ(velocity.getZ() * AIR_DRAG);
            velocity.setY(velocity.getY() * VERTICAL_DRAG);
        }

        double movedX = x - current.getX();
        double movedY = y - current.getY();
        double movedZ = z - current.getZ();
        if (Math.abs(movedX) > EPSILON || Math.abs(movedY) > EPSILON || Math.abs(movedZ) > EPSILON) {
            translate(new Vector(movedX, movedY, movedZ));
        }
    }

    private static double stepHeight(World world, double x, double y, double z,
                                     double halfWidth, double height) {
        double raisedY = y + STEP_HEIGHT;
        if (collides(world, x, raisedY, z, halfWidth, height)) return Double.NaN;

        double support = groundHeight(world, x, raisedY, z, halfWidth);
        if (Double.isNaN(support) || support <= y + EPSILON || support > y + STEP_HEIGHT + EPSILON) {
            return Double.NaN;
        }
        return collides(world, x, support, z, halfWidth, height) ? Double.NaN : support;
    }

    private static double[] findUnstuckPosition(World world, double x, double y, double z,
                                                double halfWidth, double height) {
        if (!collides(world, x, y, z, halfWidth, height)) return null;

        double bestDistance = Double.MAX_VALUE;
        double[] best = null;
        for (int yi = 0; yi <= 12; yi++) {
            double dy = yi * 0.1;
            for (int xi = -10; xi <= 10; xi++) {
                for (int zi = -10; zi <= 10; zi++) {
                    double candidateX = x + xi * 0.1;
                    double candidateY = y + dy;
                    double candidateZ = z + zi * 0.1;
                    if (collides(world, candidateX, candidateY, candidateZ, halfWidth, height)) continue;

                    double support = groundHeight(world, candidateX, candidateY, candidateZ, halfWidth);
                    if (!Double.isNaN(support) && support <= candidateY + EPSILON
                            && support >= y - EPSILON && support <= y + STEP_HEIGHT + EPSILON) {
                        candidateY = support;
                    }
                    double distance = (candidateX - x) * (candidateX - x)
                            + (candidateY - y) * (candidateY - y)
                            + (candidateZ - z) * (candidateZ - z);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = new double[]{candidateX, candidateY, candidateZ};
                    }
                }
            }
            if (best != null && yi > 0) return best;
        }
        return best;
    }

    private static boolean collides(World world, double x, double y, double z, double halfWidth, double height) {
        double minX = x - halfWidth + EPSILON;
        double maxX = x + halfWidth - EPSILON;
        double minY = y + EPSILON;
        double maxY = y + height - EPSILON;
        double minZ = z - halfWidth + EPSILON;
        double maxZ = z + halfWidth - EPSILON;
        BoundingBox bounds = new BoundingBox(minX, minY, minZ, maxX, maxY, maxZ);
        int blockMinX = (int) Math.floor(minX);
        int blockMaxX = (int) Math.floor(maxX);
        int blockMinY = (int) Math.floor(minY);
        int blockMaxY = (int) Math.floor(maxY);
        int blockMinZ = (int) Math.floor(minZ);
        int blockMaxZ = (int) Math.floor(maxZ);
        for (int bx = blockMinX; bx <= blockMaxX; bx++) {
            for (int by = blockMinY; by <= blockMaxY; by++) {
                for (int bz = blockMinZ; bz <= blockMaxZ; bz++) {
                    Block block = world.getBlockAt(bx, by, bz);
                    for (BoundingBox shape : block.getCollisionShape().getBoundingBoxes()) {
                        if (shape.clone().shift(bx, by, bz).overlaps(bounds)) return true;
                    }
                }
            }
        }
        return false;
    }

    private static double groundHeight(World world, double x, double y, double z, double halfWidth) {
        int blockMinX = (int) Math.floor(x - halfWidth + EPSILON);
        int blockMaxX = (int) Math.floor(x + halfWidth - EPSILON);
        int blockMinZ = (int) Math.floor(z - halfWidth + EPSILON);
        int blockMaxZ = (int) Math.floor(z + halfWidth - EPSILON);
        int startY = (int) Math.floor(y - EPSILON);
        for (int by = startY; by >= startY - GROUND_SCAN_DEPTH; by--) {
            double best = Double.NaN;
            for (int bx = blockMinX; bx <= blockMaxX; bx++) {
                for (int bz = blockMinZ; bz <= blockMaxZ; bz++) {
                    Block block = world.getBlockAt(bx, by, bz);
                    for (BoundingBox shape : block.getCollisionShape().getBoundingBoxes()) {
                        double top = by + shape.getMaxY();
                        if (top <= y + EPSILON && (Double.isNaN(best) || top > best)) {
                            best = top;
                        }
                    }
                }
            }
            if (!Double.isNaN(best)) return best;
        }
        return Double.NaN;
    }

    protected void playHurtSound() {
        world().playSound(anchor(), "entity.generic.hurt", SoundCategory.HOSTILE, 1f, voicePitch());
    }

    protected void playDeathSound() {
        world().playSound(anchor(), "entity.generic.death", SoundCategory.HOSTILE, 1f, voicePitch());
    }

    protected float voicePitch() {
        return 0.8f + ThreadLocalRandom.current().nextFloat() * 0.4f;
    }
}
