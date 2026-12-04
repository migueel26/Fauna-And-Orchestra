package net.migueel26.faunaandorchestra.entity.goals;

import net.migueel26.faunaandorchestra.entity.custom.village_trotters.Cornelius;
import net.migueel26.faunaandorchestra.entity.custom.village_trotters.VillageTrotterEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

public class CorneliusLeaveGoal extends Goal {
    private static final int LEAVE_TICKS = 100;
    private static final double SPEED = 1.0D;

    protected final Cornelius cornelius;
    protected Vec3 target;
    protected int leaveTicks;

    public CorneliusLeaveGoal(Cornelius cornelius) {
        this.cornelius = cornelius;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return cornelius.isLeaving();
    }

    @Override
    public boolean canContinueToUse() {
        return !cornelius.isRemoved();
    }

    @Override
    public void start() {
        leaveTicks = 0;

        // Walk away from the player if we know where they are
        Vec3 awayFrom = cornelius.getLeaveAwayFrom();
        target = awayFrom != null ? DefaultRandomPos.getPosAway(cornelius, 16, 7, awayFrom) : null;
        if (target == null) target = LandRandomPos.getPos(cornelius, 16, 7);

        if (target != null) {
            moveTo(cornelius, target);
            for (VillageTrotterEntity trotter : cornelius.getVillageTrotterEntities()) {
                // Small offset so they don't all fight for the same block
                moveTo(trotter, target.add(trotter.getRandom().nextInt(3) - 1, 0, trotter.getRandom().nextInt(3) - 1));
            }
        }
    }

    @Override
    public void tick() {
        leaveTicks++;

        if (target != null) {
            cornelius.getLookControl().setLookAt(target.x, cornelius.getEyeY(), target.z);
        }

        // They vanish after a while, or as soon as Cornelius gets there
        boolean arrived = target != null && cornelius.getNavigation().isDone() && leaveTicks > 20;
        if (leaveTicks >= LEAVE_TICKS || arrived) {
            disappear();
        }
    }

    private void moveTo(PathfinderMob mob, Vec3 pos) {
        mob.getNavigation().moveTo(pos.x, pos.y, pos.z, SPEED);
    }

    private void disappear() {
        ServerLevel level = (ServerLevel) cornelius.level();
        List<VillageTrotterEntity> trotters = cornelius.getVillageTrotterEntities();

        for (VillageTrotterEntity trotter : trotters) {
            poof(trotter, level);
        }
        poof(cornelius, level);
    }

    private void poof(Entity entity, ServerLevel level) {
        if (!entity.isRemoved()) {
            level.sendParticles(ParticleTypes.POOF, entity.getX(), entity.getY(), entity.getZ(), 30, 0.1, 0.5, 0.1, 0.3);
            entity.remove(Entity.RemovalReason.DISCARDED);
        }
    }
}
