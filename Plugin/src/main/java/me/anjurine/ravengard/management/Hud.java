package me.anjurine.ravengard.management;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import me.anjurine.ravengard.gui.HudLabels;
import me.anjurine.ravengard.gui.MinimapLabels;
import me.anjurine.ravengard.management.status.Health;
import me.anjurine.ravengard.management.status.Stamina;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Hud {
    private static final String OBJECTIVE_NAME = "rg_hud";
    private static final int SIDEBAR_ROWS = 15;

    private final Map<UUID, PlayerHud> huds = new HashMap<>();

    private void setup(Player player, Stamina.StaminaBar stamina) {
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
        refresh(player, hud, stamina);
        huds.put(player.getUniqueId(), hud);
        player.setScoreboard(board);
    }

    public void remove(Player player) {
        PlayerHud hud = huds.remove(player.getUniqueId());
        if (hud != null && player.isOnline()) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
    }

    public void update(Player player, Stamina.StaminaBar stamina) {
        PlayerHud hud = huds.get(player.getUniqueId());
        if (hud == null) {
            setup(player, stamina);
        } else {
            refresh(player, hud, stamina);
        }
    }

    public void shutdown() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (huds.containsKey(player.getUniqueId())) {
                remove(player);
            }
        }
        huds.clear();
    }

    private void refresh(Player player, PlayerHud hud, Stamina.StaminaBar stamina) {
        int maxHealth = Health.points(Health.maximum(player));
        int health = Math.clamp(Health.points(player.getHealth()), 0, maxHealth);

        String healthText = health + "/" + maxHealth;
        String staminaText = (int) Math.ceil(stamina.current()) + "/" + stamina.maximum();
        Minimap.Snapshot minimap = Minimap.capture(player);
        if (healthText.equals(hud.lastHealthText)
                && staminaText.equals(hud.lastStaminaText)
                && minimap.equals(hud.lastMinimap)) {
            return;
        }

        hud.lastHealthText = healthText;
        hud.lastStaminaText = staminaText;
        hud.lastMinimap = minimap;
        hud.hudScore.customName(HudLabels.render(healthText, staminaText, MinimapLabels.render(minimap)));
    }

    private static final class PlayerHud {
        private final Score hudScore;
        private String lastHealthText;
        private String lastStaminaText;
        private Minimap.Snapshot lastMinimap;

        private PlayerHud(Score hudScore) {
            this.hudScore = hudScore;
        }
    }
}
