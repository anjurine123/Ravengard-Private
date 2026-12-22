package me.anjurine.ravengard.entity.prop;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.RavengardEntity;
import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;

public class StaticProp extends RavengardEntity {
    private final String model;

    public StaticProp(EntityManager manager, Location anchor, String model) {
        super(manager, anchor);
        this.model = model;
    }

    @Override
    protected void create() {
        Location location = anchor();
        spawn(location, ItemDisplay.class, display -> PropDisplay.configure(display, model));
    }
}
