package me.anjurine.ravengard.entity;

import org.bukkit.Location;
import org.bukkit.entity.Interaction;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

public abstract class InteractiveEntity extends RavengardEntity implements Interactable {
    private final List<Interaction> hitboxes = new ArrayList<>();

    protected InteractiveEntity(EntityManager manager, Location anchor) {
        super(manager, anchor);
    }

    @Override
    protected final void create() {
        for (Location location : interactionLocations()) {
            Interaction hitbox = spawn(location, Interaction.class, interaction -> {
                interaction.setInteractionWidth(interactionWidth());
                interaction.setInteractionHeight(interactionHeight());
                boolean attackable = this instanceof Attackable;
                interaction.setResponsive(!attackable);
                interaction.setInvulnerable(!attackable);
                interaction.setGravity(false);
                interaction.setSilent(true);
            });
            hitboxes.add(hitbox);
        }
        createContents();
    }

    @Override
    protected void onTranslate(Vector delta) {
        for (Interaction hitbox : hitboxes) {
            hitbox.teleport(hitbox.getLocation().add(delta));
        }
    }

    protected List<Location> interactionLocations() {
        return List.of(anchor());
    }

    protected abstract void createContents();

    protected final List<Interaction> hitboxes() {
        return hitboxes;
    }

    protected final Interaction hitbox() {
        return hitboxes.isEmpty() ? null : hitboxes.get(0);
    }
}
