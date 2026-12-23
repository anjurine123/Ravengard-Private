package me.anjurine.ravengard.entity.animation;

import java.util.Objects;

public final class SampledAnimation extends EntityAnimation {
    @FunctionalInterface
    public interface Pose {
        void apply(AnimationClip clip, int frame);
    }

    private final AnimationClip clip;
    private final Pose pose;

    public SampledAnimation(AnimationClip clip, Pose pose) {
        super(Objects.requireNonNull(clip, "clip").durationTicks());
        this.clip = clip;
        this.pose = Objects.requireNonNull(pose, "pose");
    }

    @Override
    protected void onFrame(float progress) {
        pose.apply(clip, elapsedTicks() - 1);
    }
}
