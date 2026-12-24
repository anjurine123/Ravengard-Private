package me.anjurine.ravengard.entity;

import me.anjurine.ravengard.entity.animation.EntityAnimation;
import me.anjurine.ravengard.entity.model.ModelEntity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public abstract class CombatEntity extends ModelEntity implements Attackable {
    private record DamageNumber(TextDisplay display, int tick) {}

    private final List<DamageNumber> numbers = new ArrayList<>();
    private final double maxHealth;
    private double health;

    protected CombatEntity(EntityManager manager, Location feet, String modelId, double maxHealth) {
        super(manager, feet, modelId);
        if (!(maxHealth > 0)) throw new IllegalArgumentException("Health must be positive");
        this.maxHealth = maxHealth;
        this.health = maxHealth;
    }

    protected CombatEntity(EntityManager manager, Location feet, String model, double originHeight, double maxHealth) {
        super(manager, feet, model, originHeight);
        if (!(maxHealth > 0)) throw new IllegalArgumentException("Health must be positive");
        this.maxHealth = maxHealth;
        this.health = maxHealth;
    }

    public final double maxHealth() {
        return maxHealth;
    }

    public final double health() {
        return health;
    }

    public final boolean isDead() {
        return health == 0;
    }

    @Override
    public void onInteract(Player player, EquipmentSlot hand) {}

    @Override
    public final void onAttack(Player player, double damage) {
        if (!isAlive() || isDead() || !Double.isFinite(damage) || damage <= 0) return;
        health = Math.max(0, health - damage);
        tint(Color.fromRGB(0xFF6666));
        if (!isAnimating()) playImmediately(hitAnimation());
        showDamage(player, damage);
        onDamaged(player, damage);
        if (isDead()) {
            // Stop accepting hits immediately, but let the last pose and number finish.
            hitboxes().forEach(this::removeHandle);
            hitboxes().clear();
            onDeath(player);
        }
    }

    protected abstract EntityAnimation hitAnimation();

    protected void onDamaged(Player attacker, double damage) {}

    protected void onDeath(Player killer) {}

    private void showDamage(Player player, double points) {
        var random = ThreadLocalRandom.current();
        Location feet = anchor();
        Vector target = feet.toVector().add(new Vector(0, interactionHeight() * 0.78, 0));
        Vector towardPlayer = player.getLocation().toVector().subtract(feet.toVector()).setY(0);
        if (towardPlayer.isZero()) towardPlayer = feet.getDirection().setY(0);
        towardPlayer.normalize();
        final double radius = interactionWidth() / 2.0 + 0.3;
        Vector base = target.clone().add(towardPlayer.clone().multiply(radius));

        // Spread numbers on the cross-section perpendicular to the player-to-target line.
        Vector normal = target.clone().subtract(player.getEyeLocation().toVector());
        if (normal.lengthSquared() < 1e-8) normal = towardPlayer.clone().multiply(-1);
        normal.normalize();
        Vector right = normal.clone().crossProduct(new Vector(0, 1, 0));
        if (right.lengthSquared() < 1e-8) right = new Vector(1, 0, 0);
        right.normalize();
        Vector vertical = right.clone().crossProduct(normal).normalize();
        final double spread = 0.4;
        double angle = random.nextDouble(0, Math.PI * 2);
        double distance = spread * Math.sqrt(random.nextDouble());
        Vector offset = right.multiply(Math.cos(angle) * distance)
                .add(vertical.multiply(Math.sin(angle) * distance));

        String value = BigDecimal.valueOf(Math.round(points * 100), 2).stripTrailingZeros().toPlainString();
        TextDisplay display = spawn(base.add(offset).toLocation(feet.getWorld()), TextDisplay.class, text -> {
            text.text(Component.text(value, TextColor.color(0xEC7B5F)));
            text.setBillboard(Display.Billboard.CENTER);
            text.setBackgroundColor(Color.fromARGB(0));
            text.setShadowed(true);
            text.setTeleportDuration(2);
            text.setInterpolationDuration(18);
            text.setTransformation(scale(1.2f));
        });
        numbers.add(new DamageNumber(display, Bukkit.getCurrentTick()));
    }

    @Override
    public void tick() {
        super.tick();
        if (!numbers.isEmpty()) updateNumbers();
        if (isDead() && !isAnimating() && numbers.isEmpty()) remove();
    }

    private void updateNumbers() {
        int tick = Bukkit.getCurrentTick();
        if (tick - numbers.getLast().tick == 10) tint(Color.WHITE);

        numbers.removeIf(number -> {
            int age = tick - number.tick;
            if (age == 2) {
                number.display.setTransformation(scale(0));
                number.display.setInterpolationDelay(0);
            }
            if (age < 20) return false;
            removeHandle(number.display);
            return true;
        });
    }

    private static Transformation scale(float value) {
        return new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(value), new Quaternionf());
    }
}
