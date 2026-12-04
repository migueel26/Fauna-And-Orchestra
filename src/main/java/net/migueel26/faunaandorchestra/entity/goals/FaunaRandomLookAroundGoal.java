package net.migueel26.faunaandorchestra.entity.goals;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;

/** Looks around randomly, only when the entity says it can (e.g. not while playing or sleeping). */
public class FaunaRandomLookAroundGoal extends Goal {
    protected final Mob mob;
    private final BooleanSupplier canLookAround;
    private double relX;
    private double relZ;
    private int lookTime;

    public FaunaRandomLookAroundGoal(Mob mob) {
        this(mob, () -> true);
    }

    public FaunaRandomLookAroundGoal(Mob mob, BooleanSupplier canLookAround) {
        this.mob = mob;
        this.canLookAround = canLookAround;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return this.mob.getRandom().nextFloat() < 0.02F && canLookAround.getAsBoolean();
    }

    @Override
    public boolean canContinueToUse() {
        return this.lookTime >= 0;
    }

    @Override
    public void start() {
        double d0 = (Math.PI * 2) * this.mob.getRandom().nextDouble();
        this.relX = Math.cos(d0);
        this.relZ = Math.sin(d0);
        this.lookTime = 20 + this.mob.getRandom().nextInt(20);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        this.lookTime--;
        this.mob.getLookControl().setLookAt(this.mob.getX() + this.relX, this.mob.getEyeY(), this.mob.getZ() + this.relZ);
    }
}
