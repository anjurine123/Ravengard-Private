package me.anjurine;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class Hud {
    private static final String OBJECTIVE_NAME = "rg_hud";
    private static final int SIDEBAR_ROWS = 15;
    private static final int HEALTH_SCALE = 5;

    private final Map<UUID, PlayerHud> huds = new HashMap<>();

    void setup(Player player) {
        if (huds.containsKey(player.getUniqueId())) {
            return;
        }

        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = board.registerNewObjective(OBJECTIVE_NAME, Criteria.DUMMY, Component.empty());
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        objective.numberFormat(NumberFormat.blank());

        // The shader expects the bottom row at screen center + 36px.
        for (int i = 1; i < SIDEBAR_ROWS; i++) {
            Score score = objective.getScore("rg" + i);
            score.setScore(i + 1);
            score.customName(Component.empty());
        }

        Score hudScore = objective.getScore("rg0");
        hudScore.setScore(1);
        PlayerHud hud = new PlayerHud(hudScore);
        refresh(player, hud);
        huds.put(player.getUniqueId(), hud);
        player.setScoreboard(board);
    }

    void remove(Player player) {
        PlayerHud hud = huds.remove(player.getUniqueId());
        if (hud != null && player.isOnline()) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
    }

    void update(Player player) {
        PlayerHud hud = huds.get(player.getUniqueId());
        if (hud != null) {
            refresh(player, hud);
        }
    }

    void updateAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!huds.containsKey(player.getUniqueId())) {
                setup(player);
            }
            update(player);
        }
    }

    void shutdown() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (huds.containsKey(player.getUniqueId())) {
                remove(player);
            }
        }
        huds.clear();
    }

    private void refresh(Player player, PlayerHud hud) {
        double maxHealthValue = 20.0;
        var maxHealthAttribute = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealthAttribute != null) {
            maxHealthValue = maxHealthAttribute.getValue();
        }

        int maxHealth = (int) Math.round(maxHealthValue * HEALTH_SCALE);
        int health = (int) Math.round(player.getHealth() * HEALTH_SCALE);
        health = Math.max(0, Math.min(maxHealth, health));

        int maxStamina = (int) Math.round(Stamina.maxAttribute(player).getValue());
        int stamina = Math.clamp(Math.round(player.getExp() * maxStamina), 0, maxStamina);

        String healthText = health + "/" + maxHealth;
        String staminaText = stamina + "/" + maxStamina;
        if (healthText.equals(hud.lastHealthText) && staminaText.equals(hud.lastStaminaText)) {
            return;
        }

        hud.lastHealthText = healthText;
        hud.lastStaminaText = staminaText;
        hud.hudScore.customName(HudLabels.render(healthText, staminaText));
    }

    private static final class PlayerHud {
        private final Score hudScore;
        private String lastHealthText;
        private String lastStaminaText;

        private PlayerHud(Score hudScore) {
            this.hudScore = hudScore;
        }
    }
}
