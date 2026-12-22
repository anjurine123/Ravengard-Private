package me.anjurine.ravengard.entity.prop.door;

import me.anjurine.ravengard.entity.animation.EntityAnimation;

final class SwingAnimation extends EntityAnimation {
    private final Door door;

    SwingAnimation(Door door, int durationTicks) {
        super(durationTicks);
        this.door = door;
    }

    @Override
    protected void onFrame(float progress) {
        // Display transformation interpolation handles the visible swing.
    }

    @Override
    protected void onEnd() {
        door.animationFinished();
    }
}
