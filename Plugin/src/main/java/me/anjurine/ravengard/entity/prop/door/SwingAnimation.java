package me.anjurine.ravengard.entity.prop.door;

import me.anjurine.ravengard.entity.animation.EntityAnimation;

final class SwingAnimation extends EntityAnimation {
    private final Door door;
    private final boolean opening;

    SwingAnimation(Door door, boolean opening, int durationTicks) {
        super(durationTicks);
        this.door = door;
        this.opening = opening;
    }

    @Override
    protected void onStart() {
        door.applyPose(opening);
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
