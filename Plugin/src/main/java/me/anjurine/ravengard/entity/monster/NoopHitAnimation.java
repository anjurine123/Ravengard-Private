package me.anjurine.ravengard.entity.monster;

import me.anjurine.ravengard.entity.animation.EntityAnimation;

final class NoopHitAnimation extends EntityAnimation {
    NoopHitAnimation() {
        super(1);
    }

    @Override
    protected void onFrame(float progress) {
    }
}
