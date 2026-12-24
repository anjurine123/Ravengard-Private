package me.anjurine.ravengard.entity.monster;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.ActivityData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.DoNothing;
import net.minecraft.world.entity.ai.behavior.LookAtTargetSink;
import net.minecraft.world.entity.ai.behavior.MeleeAttack;
import net.minecraft.world.entity.ai.behavior.MoveToTargetSink;
import net.minecraft.world.entity.ai.behavior.RandomStroll;
import net.minecraft.world.entity.ai.behavior.RunOne;
import net.minecraft.world.entity.ai.behavior.SetWalkTargetFromAttackTargetIfTargetOutOfReach;
import net.minecraft.world.entity.ai.behavior.StartAttacking;
import net.minecraft.world.entity.ai.behavior.StopAttackingIfTargetInvalid;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.schedule.Activity;
import org.bukkit.Location;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.entity.CraftMonster;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;

import java.util.List;

final class MonsterBrain extends Monster {
    private static final List<Activity> PRIORITY = List.of(Activity.FIGHT, Activity.IDLE);
    private static final Brain.Provider<MonsterBrain> PROVIDER = Brain.provider(
            List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.NEAREST_PLAYERS), MonsterBrain::activities);

    private final MonsterEntity owner;
    private final EntityDimensions size;
    private final double attackStartRange;
    private CraftMonster eventView;

    MonsterBrain(MonsterEntity owner) {
        // LivingEntity requires a registered type for its default attribute map.
        super(EntityTypes.ZOMBIE, ((CraftWorld) owner.world()).getHandle());
        this.owner = owner;
        size = EntityDimensions.fixed(owner.interactionWidth(), owner.interactionHeight());
        attackStartRange = owner.attackStartRange();
        refreshDimensions();
        Location feet = owner.anchor();
        setPos(feet.getX(), feet.getY(), feet.getZ());
        setYRot(feet.getYaw());
        yBodyRot = yHeadRot = feet.getYaw();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return size == null ? super.getDefaultDimensions(pose) : size;
    }

    @Override
    public CraftMonster getBukkitEntity() {
        // Paper's pathfinding and targeting events need a view of this custom class.
        if (eventView == null) eventView = new CraftMonster(level().getCraftServer(), this);
        return eventView;
    }

    @Override
    protected Brain<MonsterBrain> makeBrain(Brain.Packed packed) {
        return PROVIDER.makeBrain(this, packed);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Brain<MonsterBrain> getBrain() {
        return (Brain<MonsterBrain>) super.getBrain();
    }

    private List<ActivityData<MonsterBrain>> activities() {
        return List.of(
                ActivityData.create(Activity.CORE, 0, ImmutableList.of(new LookAtTargetSink(45, 90), new MoveToTargetSink())),
                ActivityData.create(Activity.IDLE, 10, ImmutableList.of(
                        StartAttacking.<MonsterBrain>create((level, body) -> body.getBrain()
                                .getMemory(MemoryModuleType.NEAREST_VISIBLE_ATTACKABLE_PLAYER)),
                        new RunOne<MonsterBrain>(List.of(Pair.of(RandomStroll.stroll(0.6f, 5, 2), 1),
                                Pair.of(new DoNothing(30, 60), 2))))),
                ActivityData.create(Activity.FIGHT, 10, ImmutableList.of(
                        StopAttackingIfTargetInvalid.<MonsterBrain>create(
                                (level, target) -> !closerThan(target, getAttributeValue(Attributes.FOLLOW_RANGE)),
                                (level, body, target) -> body.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET), true),
                        SetWalkTargetFromAttackTargetIfTargetOutOfReach.create(1.0f),
                        MeleeAttack.<MonsterBrain>create(body -> !body.owner.isAttacking(), 20)),
                        MemoryModuleType.ATTACK_TARGET));
    }

    void step(boolean grounded) {
        setOnGround(grounded);
        tickCount++;
        serverAiStep();
        LivingEntity target = getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
        if (target != null && isWithinMeleeAttackRange(target)) lookAt(target, 45, 30);
        yBodyRot = getYRot();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        getBrain().tick(level, this);
        getBrain().setActiveActivityToFirstValid(PRIORITY);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        // Adventure maps run on peaceful; retain player eligibility independently of difficulty.
        return target instanceof ServerPlayer player && player.level() == level() && !player.hasDisconnected()
                && !player.isCreative() && player.canBeSeenAsEnemy() && !isAlliedTo(player);
    }

    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        return distanceToSqr(target) <= attackStartRange * attackStartRange;
    }

    void retaliate(Player attacker) {
        ServerPlayer player = ((CraftPlayer) attacker).getHandle();
        if (!canAttack(player)) return;
        getBrain().eraseMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, player);
    }

    @Override
    public void swingForAttack(InteractionHand hand) {
        // The model supplies the swing; there is no tracked NMS entity to animate.
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (target instanceof ServerPlayer player && canHit(player)) {
            owner.beginAttack(player.getBukkitEntity());
        }
        return false; // MeleeAttack starts the animation, never immediate damage.
    }

    boolean canHit(Player target) {
        return canHit(((CraftPlayer) target).getHandle());
    }

    private boolean canHit(ServerPlayer target) {
        return owner.isAlive() && !owner.isDead() && getBrain().isMemoryValue(MemoryModuleType.ATTACK_TARGET, target)
                && canAttack(target) && distanceToSqr(target) <= owner.meleeReach() * owner.meleeReach()
                && hasLineOfSight(target);
    }
}
