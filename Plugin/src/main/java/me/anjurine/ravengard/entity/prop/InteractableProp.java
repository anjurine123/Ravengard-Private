package me.anjurine.ravengard.entity.prop;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.InteractiveEntity;
import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;

public abstract class InteractableProp extends InteractiveEntity {
    private final String model;
    private ItemDisplay display;

    protected InteractableProp(EntityManager manager, Location anchor, String model) {
        super(manager, anchor);
        this.model = model;
    }

    @Override
    protected void createContents() {
        Location location = anchor();
        display = spawn(location, ItemDisplay.class, entity -> PropDisplay.configure(entity, model));
    }

    protected final ItemDisplay display() {
        return display;
    }
}
