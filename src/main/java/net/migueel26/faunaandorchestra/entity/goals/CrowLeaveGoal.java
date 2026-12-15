package net.migueel26.faunaandorchestra.entity.goals;

import net.migueel26.faunaandorchestra.entity.custom.CrowEntity;
import net.migueel26.faunaandorchestra.entity.spawn.CrowRaidSpawner;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Raiders fly away and disappear once they have eaten, or if they couldn't find anything for a while.
 */
public class CrowLeaveGoal extends Goal {
    private static final double SPEED = 1.0;
    private static final double LEAVE_DISTANCE = 64.0;
    private static final int LEAVE_HEIGHT = 20;
    // Disappears once this far from where it started leaving, or after this time
    private static final double DESPAWN_DISTANCE = 40.0;
    private static final int MAX_LEAVE_TIME = 200;

    private final CrowEntity crow;
    private Vec3 start = Vec3.ZERO;
    private Vec3 destination = Vec3.ZERO;
    private int ticks;

    public CrowLeaveGoal(CrowEntity crow) {
        this.crow = crow;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!this.crow.isRaider()) return false;
        if (!this.crow.isLeaving() && this.crow.getRaidTicks() > CrowRaidSpawner.GIVE_UP_TIME && this.crow.getTarget() == null) {
            this.crow.setLeaving(true);
        }
        return this.crow.isLeaving();
    }

    @Override
    public void start() {
        this.crow.setTarget(null);
        this.ticks = 0;
        this.start = this.crow.position();
        float angle = this.crow.getRandom().nextFloat() * Mth.TWO_PI;
        this.destination = this.start.add(Mth.cos(angle) * LEAVE_DISTANCE, LEAVE_HEIGHT, Mth.sin(angle) * LEAVE_DISTANCE);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        this.ticks++;
        this.crow.getMoveControl().setWantedPosition(this.destination.x, this.destination.y, this.destination.z, SPEED);
        if (this.ticks > MAX_LEAVE_TIME || this.crow.position().distanceToSqr(this.start) > DESPAWN_DISTANCE * DESPAWN_DISTANCE) {
            this.crow.discard();
        }
    }
}
