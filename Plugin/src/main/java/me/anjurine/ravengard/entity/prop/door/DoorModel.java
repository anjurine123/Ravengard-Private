package me.anjurine.ravengard.entity.prop.door;

public enum DoorModel {
    ROOM_DOOR("room", "item/gameplay/doors/door_1", "item/gameplay/doors/door_1_top",
            2, 3, 1.05f, 3.0f, 1.5f, 0.75f, 1.0f, 20);

    private final String id;
    private final String leafModel;
    private final String topModel;
    private final int width;
    private final int height;
    private final float interactionWidth;
    private final float interactionHeight;
    private final float displayHeight;
    private final float leafViewRange;
    private final float topViewRange;
    private final int animationTicks;

    DoorModel(String id, String leafModel, String topModel, int width, int height,
              float interactionWidth, float interactionHeight, float displayHeight,
              float leafViewRange, float topViewRange, int animationTicks) {
        this.id = id;
        this.leafModel = leafModel;
        this.topModel = topModel;
        this.width = width;
        this.height = height;
        this.interactionWidth = interactionWidth;
        this.interactionHeight = interactionHeight;
        this.displayHeight = displayHeight;
        this.leafViewRange = leafViewRange;
        this.topViewRange = topViewRange;
        this.animationTicks = animationTicks;
    }

    public String id() {
        return id;
    }

    public String leafModel() {
        return leafModel;
    }

    public String topModel() {
        return topModel;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public float interactionWidth() {
        return interactionWidth;
    }

    public float interactionHeight() {
        return interactionHeight;
    }

    public float displayHeight() {
        return displayHeight;
    }

    public float leafViewRange() {
        return leafViewRange;
    }

    public float topViewRange() {
        return topViewRange;
    }

    public int animationTicks() {
        return animationTicks;
    }

    public static DoorModel byId(String id) {
        for (DoorModel model : values()) {
            if (model.id.equalsIgnoreCase(id)) return model;
        }
        if (id.equalsIgnoreCase("door_1") || id.equalsIgnoreCase("room_door")) return ROOM_DOOR;
        throw new IllegalArgumentException("Unknown door model: " + id);
    }
}
