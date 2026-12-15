package net.migueel26.faunaandorchestra.entity.goals;

import net.migueel26.faunaandorchestra.entity.custom.CrowEntity;
import net.migueel26.faunaandorchestra.util.CrowUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * State machine. CIRCLE over the target, SWOOP down to hit it and RETREAT back into the sky.
 * Crows take turns: a crow won't swoop while another one is swooping at the same target.
 */
public class CrowSwoopAttackGoal extends Goal {
    private static final double CIRCLE_SPEED = 0.8;
    private static final double SWOOP_SPEED = 1.6;
    private static final double RETREAT_SPEED = 1.0;

    private static final float CIRCLE_RADIUS = 6.0F;
    private static final int CIRCLE_HEIGHT = 10;
    private static final int MIN_CIRCLE_TIME = 40;
    private static final int MAX_CIRCLE_TIME = 80;
    // Waiting time when another crow is swooping
    private static final int MIN_TURN_WAIT = 10;
    private static final int MAX_TURN_WAIT = 20;
    // Other crows taking turns with this one
    private static final double TURN_RADIUS = 32.0;

    private static final int MAX_SWOOP_TIME = 60;
    private static final int MAX_RETREAT_TIME = 50;
    private static final int MIN_RETREAT_HEIGHT = 12;
    private static final int MAX_RETREAT_HEIGHT = 15;
    private static final double RETREAT_DISTANCE = 5.0;

    private enum Phase { CIRCLE, SWOOP, RETREAT }

    private final CrowEntity crow;
    private Phase phase = Phase.CIRCLE;
    private int phaseTicks;
    private int circleTime;
    private float angle;
    private Vec3 retreatPoint = Vec3.ZERO;

    public CrowSwoopAttackGoal(CrowEntity crow) {
        this.crow = crow;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.crow.getTarget();
        return target != null && target.isAlive() && !this.crow.isLeaving()
                && this.crow.level().getDifficulty() != Difficulty.PEACEFUL
                && this.crow.canAttack(target);
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public void start() {
        this.crow.setEating(false);
        LivingEntity target = this.crow.getTarget();
        this.angle = (float) Mth.atan2(this.crow.getZ() - target.getZ(), this.crow.getX() - target.getX());
        startCircling();
    }

    @Override
    public void stop() {
        this.crow.setSwooping(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = this.crow.getTarget();
        if (target == null) return;
        this.phaseTicks++;

        switch (this.phase) {
            case CIRCLE -> tickCircle(target);
            case SWOOP -> tickSwoop(target);
            case RETREAT -> tickRetreat();
        }
    }

    private void tickCircle(LivingEntity target) {
        double speed = CIRCLE_SPEED * this.crow.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FLYING_SPEED);
        float direction = this.crow.isClockwise() ? 1.0F : -1.0F;
        this.angle += direction * (float) (speed / CIRCLE_RADIUS);
        double y = target.getY() + CIRCLE_HEIGHT;
        this.crow.getMoveControl().setWantedPosition(
                target.getX() + Mth.cos(this.angle + direction * 0.6F) * CIRCLE_RADIUS, y,
                target.getZ() + Mth.sin(this.angle + direction * 0.6F) * CIRCLE_RADIUS, CIRCLE_SPEED);

        if (this.phaseTicks < this.circleTime) return;

        if (someoneElseIsSwooping(target)) {
            this.circleTime += Mth.nextInt(this.crow.getRandom(), MIN_TURN_WAIT, MAX_TURN_WAIT);
            return;
        }
        this.phase = Phase.SWOOP;
        this.phaseTicks = 0;
        this.crow.setSwooping(true);
    }

    private void tickSwoop(LivingEntity target) {
        this.crow.getMoveControl().setWantedPosition(target.getX(), target.getY(0.5), target.getZ(), SWOOP_SPEED);
        this.crow.getLookControl().setLookAt(target);

        if (this.crow.getBoundingBox().inflate(0.3).intersects(target.getBoundingBox())) {
            if (this.crow.doHurtTarget(target) && target instanceof Player player) {
                CrowUtil.dropCotton(player);
            }
            startRetreat(target);
        } else if (this.phaseTicks > MAX_SWOOP_TIME || this.crow.horizontalCollision) {
            startRetreat(target);
        }
    }

    private void tickRetreat() {
        this.crow.getMoveControl().setWantedPosition(this.retreatPoint.x, this.retreatPoint.y, this.retreatPoint.z, RETREAT_SPEED);
        if (this.phaseTicks > MAX_RETREAT_TIME || this.crow.position().distanceToSqr(this.retreatPoint) < 4.0) {
            this.angle = (float) Mth.atan2(this.crow.getZ() - this.retreatPoint.z, this.crow.getX() - this.retreatPoint.x);
            startCircling();
        }
    }

    private void startCircling() {
        this.phase = Phase.CIRCLE;
        this.phaseTicks = 0;
        this.circleTime = Mth.nextInt(this.crow.getRandom(), MIN_CIRCLE_TIME, MAX_CIRCLE_TIME);
        this.crow.setSwooping(false);
    }

    // Keeps flying in the same direction and climbs, so the player can't reach it
    private void startRetreat(LivingEntity target) {
        this.phase = Phase.RETREAT;
        this.phaseTicks = 0;
        this.crow.setSwooping(false);

        Vec3 away = new Vec3(this.crow.getX() - target.getX(), 0, this.crow.getZ() - target.getZ());
        Vec3 velocity = this.crow.getDeltaMovement().multiply(1, 0, 1);
        if (velocity.lengthSqr() > 1.0E-4) away = velocity;
        if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
        away = away.normalize().scale(RETREAT_DISTANCE);

        this.retreatPoint = new Vec3(target.getX() + away.x,
                target.getY() + Mth.nextInt(this.crow.getRandom(), MIN_RETREAT_HEIGHT, MAX_RETREAT_HEIGHT),
                target.getZ() + away.z);
    }

    private boolean someoneElseIsSwooping(LivingEntity target) {
        return !this.crow.level().getEntitiesOfClass(CrowEntity.class, this.crow.getBoundingBox().inflate(TURN_RADIUS),
                other -> other != this.crow && other.isSwooping() && other.getTarget() == target).isEmpty();
    }
}
