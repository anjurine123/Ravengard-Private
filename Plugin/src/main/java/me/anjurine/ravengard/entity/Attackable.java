package me.anjurine.ravengard.entity;

import org.bukkit.entity.Player;

public interface Attackable {
    void onAttack(Player player, double damage);
}
