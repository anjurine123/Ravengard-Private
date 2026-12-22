package me.anjurine.ravengard.entity;

import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;

public interface Interactable {
    float interactionWidth();

    float interactionHeight();

    void onInteract(Player player, EquipmentSlot hand);
}
