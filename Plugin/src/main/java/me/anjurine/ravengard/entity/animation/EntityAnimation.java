package me.anjurine.ravengard.entity.animation;

public abstract class EntityAnimation {
    private final int durationTicks;
    private int elapsed;
    private boolean started;

    protected EntityAnimation(int durationTicks) {
        if (durationTicks <= 0) throw new IllegalArgumentException("durationTicks must be positive");
        this.durationTicks = durationTicks;
    }

    final boolean advance() {
        if (!started) {
            started = true;
            onStart();
        }
        elapsed++;
        onFrame(Math.min(1f, (float) elapsed / durationTicks));
        if (elapsed < durationTicks) return false;
        onEnd();
        return true;
    }

    protected final int elapsedTicks() {
        return elapsed;
    }

    protected void onStart() {}

    protected abstract void onFrame(float progress);

    protected void onEnd() {}
}
