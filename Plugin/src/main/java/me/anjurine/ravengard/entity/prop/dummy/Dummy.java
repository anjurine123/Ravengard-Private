package me.anjurine.ravengard.entity.prop.dummy;

import me.anjurine.ravengard.entity.CombatEntity;
import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.animation.EntityAnimation;
import me.anjurine.ravengard.entity.model.ModelPart;
import org.bukkit.Location;

public final class Dummy extends CombatEntity {
    private ModelPart top, torso, head, rightArm, leftArm;

    public Dummy(EntityManager manager, Location feet) {
        super(manager, feet, "training_dummy", 1.4375, Double.POSITIVE_INFINITY);
    }

    @Override
    public float interactionWidth() {
        return 0.6f;
    }

    @Override
    public float interactionHeight() {
        return 1.8f;
    }

    @Override
    protected void createContents() {
        // Parent-relative pivots in blocks. The stand stays fixed while the upper post bends.
        part("root", null, 0.5f, -1.44f, 0.5f);
        top = part("top", null, 0.00068125f, -1.3458657f, 0);
        torso = part("torso", top, -0.00068125f, 0.62461564f, 0);
        head = part("head", torso, 0, 0.6875f, 0);
        rightArm = part("arm_r", torso, -0.26935625f, 0.52854443f, 0);
        leftArm = part("arm_l", torso, 0.2235075f, 0.52183438f, 0);
    }

    @Override
    protected EntityAnimation hitAnimation() {
        return new DummyHit(this);
    }

    void pose(float post, float body, float neck, float right, float left) {
        top.rotate(post, 0, 0);
        torso.rotate(body, 0, 0);
        head.rotate(neck, 0, 0);
        rightArm.rotate(0, right, 0);
        leftArm.rotate(0, left, 0);
        applyPose();
    }
}
