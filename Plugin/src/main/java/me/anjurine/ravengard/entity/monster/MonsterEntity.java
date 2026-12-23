package me.anjurine.ravengard.entity.monster;

import me.anjurine.ravengard.entity.CombatEntity;
import me.anjurine.ravengard.entity.EntityManager;
import org.bukkit.Location;

public abstract class MonsterEntity extends CombatEntity {
    protected MonsterEntity(EntityManager manager, Location feet, String model, double originHeight, double maxHealth) {
        super(manager, feet, model, originHeight, maxHealth);
        if (!Double.isFinite(maxHealth)) throw new IllegalArgumentException("Monster health must be finite");
    }

    protected MonsterEntity(EntityManager manager, Location feet, String modelId, double maxHealth) {
        super(manager, feet, modelId, maxHealth);
        if (!Double.isFinite(maxHealth)) throw new IllegalArgumentException("Monster health must be finite");
    }
}
