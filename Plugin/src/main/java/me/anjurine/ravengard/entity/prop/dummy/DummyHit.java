package me.anjurine.ravengard.entity.prop.dummy;

import me.anjurine.ravengard.entity.animation.EntityAnimation;

final class DummyHit extends EntityAnimation {
    // Local joint angles in degrees, one sample per server tick in packet order.
    private record Frame(float post, float body, float neck, float rightArm, float leftArm) {}

    private static final Frame[] FRAMES = {
            new Frame(-10.368469f, 5.302357f, 1.166747f, 1.969641f, -1.662743f),
            new Frame(-24.899456f, 12.719726f, 15.239835f, 24.213983f, -20.358585f),
            new Frame(-34.481007f, 17.392401f, 26.859876f, 51.307817f, -43.172594f),
            new Frame(-30.420475f, 14.500294f, 8.584800f, 65.226490f, -55.117891f),
            new Frame(-14.531251f, 4.843749f, -24.999994f, 49.607875f, -42.635505f),
            new Frame(1.920521f, -4.700287f, -25.206560f, 13.195702f, -12.991076f),
            new Frame(7.702403f, -7.164844f, -16.806081f, -19.840860f, 13.874100f),
            new Frame(1.259606f, -1.059660f, -5.226443f, -26.956798f, 19.298826f),
            new Frame(-9.142687f, 7.655153f, 10.634653f, -10.244603f, 4.835595f),
            new Frame(-15f, 12.5f, 15.263750f, 12.284180f, -14.217935f),
            new Frame(-12.060119f, 10.021351f, 11.072726f, 22.760464f, -22.591295f),
            new Frame(-4.980302f, 3.920261f, -4.299004f, 16.422254f, -15.867720f),
            new Frame(1.379733f, -1.551022f, -10.504666f, 3.412093f, -3.113506f),
            new Frame(3.048717f, -2.947474f, -5.905925f, -6.751427f, 6.760328f),
            new Frame(3.222664f, -3.046884f, -0.670686f, -8.330915f, 8.330915f),
            new Frame(2.820024f, -2.640024f, 5.397435f, -7.659653f, 7.659653f),
            new Frame(2.068620f, -1.929399f, 7.526217f, -5.810823f, 5.810823f),
            new Frame(1.196267f, -1.117516f, 5.579881f, -3.464555f, 3.464555f),
            new Frame(0.430788f, -0.406881f, 2.328687f, -1.300912f, 1.300912f),
            new Frame(0, 0, 0, 0, 0)
    };

    private final Dummy dummy;

    DummyHit(Dummy dummy) {
        super(FRAMES.length);
        this.dummy = dummy;
    }

    @Override
    protected void onFrame(float progress) {
        Frame frame = FRAMES[elapsedTicks() - 1];
        dummy.pose(frame.post, frame.body, frame.neck, frame.rightArm, frame.leftArm);
    }
}
