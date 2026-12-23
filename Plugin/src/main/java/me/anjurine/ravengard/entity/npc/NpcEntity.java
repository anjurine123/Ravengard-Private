package me.anjurine.ravengard.entity.npc;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.model.ModelEntity;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;

public abstract class NpcEntity extends ModelEntity {
    protected NpcEntity(EntityManager manager, Location feet, String modelId) {
        super(manager, feet, modelId);
    }

    @Override
    protected void createContents() {
        createModel();
    }

    @Override
    public float interactionWidth() {
        return 0.6f;
    }

    @Override
    public float interactionHeight() {
        return 1.8f;
    }

    @Override
    public abstract void onInteract(Player player, EquipmentSlot hand);
}
