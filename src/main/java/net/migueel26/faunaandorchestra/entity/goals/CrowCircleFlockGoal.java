package net.migueel26.faunaandorchestra.entity.goals;

import net.migueel26.faunaandorchestra.entity.custom.CrowEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Default crow behaviour: circle around the flock anchor.
 * Every crow uses its own radius and height for variety
 */
public class CrowCircleFlockGoal extends Goal {
    private static final double SPEED = 0.6;
    private static final float MIN_RADIUS = 6.0F;
    private static final float MAX_RADIUS = 10.0F;
    private static final float MAX_HEIGHT_OFFSET = 2.0F;
    // The crow always aims at a point of the circle a bit ahead of where it is (in radians),
    // so it keeps moving around it. If it is away from the circle, it joins it smoothly
    private static final float LOOK_AHEAD = 0.6F;

    private final CrowEntity crow;
    private float radius;
    private float heightOffset;

    public CrowCircleFlockGoal(CrowEntity crow) {
        this.crow = crow;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return !this.crow.isLeaving();
    }

    @Override
    public void start() {
        this.radius = Mth.randomBetween(this.crow.getRandom(), MIN_RADIUS, MAX_RADIUS);
        this.heightOffset = Mth.randomBetween(this.crow.getRandom(), -MAX_HEIGHT_OFFSET, MAX_HEIGHT_OFFSET);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        Vec3 anchor = this.crow.getFlockAnchor();
        float direction = this.crow.isClockwise() ? 1.0F : -1.0F;

        // Angle of the crow around the anchor right now
        float angle = (float) Mth.atan2(this.crow.getZ() - anchor.z, this.crow.getX() - anchor.x) + direction * LOOK_AHEAD;
        double x = anchor.x + Mth.cos(angle) * this.radius;
        double y = anchor.y + this.heightOffset;
        double z = anchor.z + Mth.sin(angle) * this.radius;
        this.crow.getMoveControl().setWantedPosition(x, y, z, SPEED);
    }
}
