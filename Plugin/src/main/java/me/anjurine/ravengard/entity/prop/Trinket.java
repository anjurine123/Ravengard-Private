package me.anjurine.ravengard.entity.prop;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.management.item.ItemRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;

import java.util.List;

public final class Trinket extends InteractableProp {
    private final String itemId;
    private final Runnable onPickup;

    public Trinket(EntityManager manager, Location center, String model, String itemId, Runnable onPickup) {
        super(manager, center, model);
        this.itemId = itemId;
        this.onPickup = onPickup;
    }

    @Override
    protected List<Location> interactionLocations() {
        return List.of(anchor().subtract(0, 0.5, 0));
    }

    @Override
    public float interactionWidth() {
        return 1f;
    }

    @Override
    public float interactionHeight() {
        return 1f;
    }

    @Override
    public void onInteract(Player player, EquipmentSlot hand) {
        if (hand != EquipmentSlot.HAND || !isAlive() || !display().isValid() || !hitbox().isValid()) return;
        if (player.isDead() || player.getGameMode() == GameMode.SPECTATOR) return;
        if (!player.getInventory().addItem(ItemRegistry.create(itemId)).isEmpty()) {
            player.sendActionBar(Component.text("Inventory full!", NamedTextColor.RED));
            return;
        }
        onPickup.run();
        remove();
        player.playSound(anchor(), Sound.ENTITY_ITEM_PICKUP, 0.5f, 1f);
    }
}
