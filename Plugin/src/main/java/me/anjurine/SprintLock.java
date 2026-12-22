package me.anjurine;

import org.bukkit.entity.Player;

final class SprintLock {
    private boolean active;

    boolean isActive() {
        return active;
    }

    void apply(Player player) {
        active = true;
        if (player.isSprinting()) {
            player.setSprinting(false);
        }

        final int lock = 6;
        int food = Math.min(player.getFoodLevel(), lock);
        player.sendHealthUpdate(displayedHealth(player), food, 0.0f);
    }

    void release(Player player) {
        if (active) {
            active = false;
            player.sendHealthUpdate();
        }
    }

    private double displayedHealth(Player player) {
        if (!player.isHealthScaled()) {
            return player.getHealth();
        }
        return player.getHealth() * player.getHealthScale() / Health.maximum(player);
    }
}
