package net.migueel26.faunaandorchestra.entity.goals;

import net.migueel26.faunaandorchestra.entity.custom.CrowEntity;
import net.migueel26.faunaandorchestra.entity.spawn.CrowRaidSpawner;
import net.migueel26.faunaandorchestra.util.CrowUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Crows fly to mature cotton, hover over it (EAT_HEIGHT) and eat it little by little
 * (the crop loses one age stage every few seconds and  finally breaks).
 * Used by both wild crows and raiders. Players getting close scare them away.
 */
public class CrowEatCottonGoal extends Goal {
    private static final int SEARCH_INTERVAL = 40;
    private static final int SEARCH_RADIUS = 24;
    // Only the closest candidates are checked against scarecrows
    private static final int MAX_CANDIDATES = 3;
    private static final double CLAIM_RADIUS = 32.0;

    // Height of the crow's feet over the bottom of the crop block while eating
    private static final double EAT_HEIGHT = 0.5;

    private static final double APPROACH_SPEED = 0.8;
    private static final double HOVER_SPEED = 0.3;
    private static final int MAX_APPROACH_TIME = 400;
    // ~20 seconds from fully grown until the crop breaks
    private static final int EAT_TIME = 400;

    private static final double SCARE_DISTANCE = 4.0;
    // No need to look for players every tick
    private static final int SCARE_CHECK_INTERVAL = 5;
    private static final int SCARED_COOLDOWN = 600;
    private static final int STUCK_COOLDOWN = 200;
    // Wild crows go back to their flock for a while before eating again
    private static final int WILD_COOLDOWN = 2400;
    // How long the flock leader stops moving the anchor while someone eats
    private static final int DRIFT_PAUSE = 40;

    private final CrowEntity crow;
    @Nullable private BlockPos crop;
    private boolean eating;
    private int ticks;
    private int ticksPerStage;

    public CrowEatCottonGoal(CrowEntity crow) {
        this.crow = crow;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.crow.isLeaving() || this.crow.getTarget() != null || this.crow.getEatCooldown() > 0) return false;
        if (this.crow.getCropsLeft() <= 0) return false;
        if (this.crow.getRandom().nextInt(reducedTickDelay(SEARCH_INTERVAL)) != 0) return false;
        if (!(this.crow.level() instanceof ServerLevel level)) return false;

        this.crop = findCrop(level);
        return this.crop != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.crop != null && !this.crow.isLeaving() && this.crow.getTarget() == null;
    }

    @Override
    public void start() {
        this.crow.setTargetCrop(this.crop);
        this.eating = false;
        this.ticks = 0;
    }

    @Override
    public void stop() {
        this.crow.setEating(false);
        this.crow.setTargetCrop(null);
        this.crop = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (this.crop == null) return;
        this.ticks++;
        this.crow.pauseFlockDrift(DRIFT_PAUSE);

        if (this.ticks % SCARE_CHECK_INTERVAL == 0 && isPlayerTooClose()) {
            // Fly away and leave the crop half eaten
            this.crow.setEatCooldown(this.crow.isRaider() ? CrowRaidSpawner.RAIDER_SCARED_COOLDOWN : SCARED_COOLDOWN);
            this.crow.setDeltaMovement(this.crow.getDeltaMovement().add(0, 0.4, 0));
            this.crop = null;
            return;
        }

        BlockState state = this.crow.level().getBlockState(this.crop);
        // Eaten (or broken) by someone else
        if (this.eating ? !(state.getBlock() instanceof CropBlock) : !CrowUtil.isMatureCotton(state)) {
            this.crop = null;
            return;
        }

        // Hovers over the crop
        Vec3 hover = getHoverPosition(this.crop);
        if (!this.eating) {
            this.crow.getMoveControl().setWantedPosition(hover.x, hover.y, hover.z, APPROACH_SPEED);
            if (this.crow.position().distanceToSqr(hover) < 0.16) {
                startEating((CropBlock) state.getBlock(), state);
            } else if (this.ticks > MAX_APPROACH_TIME) {
                this.crow.setEatCooldown(STUCK_COOLDOWN);
                this.crop = null;
            }
            return;
        }

        this.crow.getMoveControl().setWantedPosition(hover.x, hover.y, hover.z, HOVER_SPEED);
        this.crow.getLookControl().setLookAt(Vec3.atCenterOf(this.crop));
        if (this.ticks % this.ticksPerStage == 0) {
            eatStage((CropBlock) state.getBlock(), state);
        }
    }

    private void startEating(CropBlock crop, BlockState state) {
        this.eating = true;
        this.ticks = 0;
        // One stage per age plus the last one, where the crop breaks
        this.ticksPerStage = Math.max(1, EAT_TIME / (crop.getAge(state) + 1));
        this.crow.setEating(true);
    }

    private void eatStage(CropBlock crop, BlockState state) {
        int age = crop.getAge(state);
        if (age > 0) {
            // Crop break particles and sound
            this.crow.level().levelEvent(2001, this.crop, Block.getId(state));
            this.crow.level().setBlock(this.crop, crop.getStateForAge(age - 1), Block.UPDATE_CLIENTS);
            return;
        }

        // Nothing left: the crop breaks without drops
        this.crow.level().destroyBlock(this.crop, false, this.crow);
        finishCrop();
    }

    private void finishCrop() {
        this.crop = null;
        int cropsLeft = this.crow.getCropsLeft() - 1;
        this.crow.setCropsLeft(cropsLeft);
        if (cropsLeft > 0) return;

        if (this.crow.isRaider()) {
            this.crow.setLeaving(true);
        } else {
            // Back to the flock, and a new amount of crops next time
            this.crow.setEatCooldown(WILD_COOLDOWN);
            this.crow.setCropsLeft(-1);
        }
    }

    private boolean isPlayerTooClose() {
        Player player = this.crow.level().getNearestPlayer(this.crow.getX(), this.crow.getY(), this.crow.getZ(), SCARE_DISTANCE, EntitySelector.NO_SPECTATORS);
        return player != null;
    }

    private static Vec3 getHoverPosition(BlockPos crop) {
        return Vec3.atBottomCenterOf(crop).add(0, EAT_HEIGHT, 0);
    }

    @Nullable
    private BlockPos findCrop(ServerLevel level) {
        // We use POI search
        List<BlockPos> cotton = CrowUtil.findMatureCotton(level, this.crow.blockPosition(), SEARCH_RADIUS);
        if (cotton.isEmpty()) return null;

        List<BlockPos> claimed = level.getEntitiesOfClass(CrowEntity.class, this.crow.getBoundingBox().inflate(CLAIM_RADIUS),
                        other -> other != this.crow && other.getTargetCrop() != null)
                .stream().map(CrowEntity::getTargetCrop).toList();

        List<BlockPos> candidates = cotton.stream()
                .filter(pos -> !claimed.contains(pos))
                // The crow has to fit over the crop (cotton has no collision, so it doesn't count)
                .filter(pos -> level.noCollision(this.crow, this.crow.getDimensions(this.crow.getPose()).makeBoundingBox(getHoverPosition(pos))))
                .sorted(Comparator.comparingDouble(pos -> pos.distToCenterSqr(this.crow.position())))
                .limit(MAX_CANDIDATES)
                .toList();

        for (BlockPos pos : candidates) {
            if (!CrowUtil.isProtectedByScarecrow(level, pos)) {
                return pos;
            }
        }
        return null;
    }
}
