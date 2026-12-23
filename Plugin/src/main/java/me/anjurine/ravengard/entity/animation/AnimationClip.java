package me.anjurine.ravengard.entity.animation;

import java.util.List;

public final class AnimationClip {
    public record Joint(float pitch, float yaw, float roll) {}

    private final String id;
    private final int durationTicks;
    private final List<String> parts;
    private final Joint[][] frames;

    AnimationClip(String id, int durationTicks, List<String> parts, Joint[][] frames) {
        this.id = id;
        this.durationTicks = durationTicks;
        this.parts = List.copyOf(parts);
        this.frames = frames;
    }

    public String id() {
        return id;
    }

    public int durationTicks() {
        return durationTicks;
    }

    public List<String> parts() {
        return parts;
    }

    public Joint joint(int frame, int part) {
        return frames[frame][part];
    }
}
