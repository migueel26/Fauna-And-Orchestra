package net.migueel26.faunaandorchestra.entity.custom;

import net.migueel26.faunaandorchestra.entity.goals.CrowCircleFlockGoal;
import net.migueel26.faunaandorchestra.entity.goals.CrowEatCottonGoal;
import net.migueel26.faunaandorchestra.entity.goals.CrowLeaveGoal;
import net.migueel26.faunaandorchestra.entity.goals.CrowSwoopAttackGoal;
import net.migueel26.faunaandorchestra.entity.spawn.CrowRaidSpawner;
import net.migueel26.faunaandorchestra.sound.ModSounds;
import net.migueel26.faunaandorchestra.util.CrowUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.ResetUniversalAngerTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

/** Raider crows are the ones spawned by {@link net.migueel26.faunaandorchestra.entity.spawn.CrowRaidSpawner}:
 * they only come to eat cotton and disappear afterwards. It's like a Crow variant.
 */
public class CrowEntity extends Animal implements NeutralMob, GeoEntity, FlyingAnimal {
    protected static final EntityDataAccessor<Boolean> IS_EATING = SynchedEntityData.defineId(CrowEntity.class, EntityDataSerializers.BOOLEAN);

    protected static final RawAnimation IDLE = RawAnimation.begin().thenPlay("idle");
    protected static final RawAnimation EATING = RawAnimation.begin().thenPlay("eating");
    protected static final RawAnimation FLYING = RawAnimation.begin().thenPlay("flying");

    // Crows' movement consists on flying in circles around an anchor which drifts
    // Anchor height over the ground
    public static final int MIN_FLIGHT_HEIGHT = 8;
    public static final int MAX_FLIGHT_HEIGHT = 12;
    // Anchor drift, how often and how far it moves
    private static final int MIN_DRIFT_DELAY = 600;
    private static final int MAX_DRIFT_DELAY = 1200;
    private static final int MIN_DRIFT_DISTANCE = 10;
    private static final int MAX_DRIFT_DISTANCE = 20;
    // Max turn of the drift direction every time it moves, so the flock doesn't zigzag
    private static final float MAX_DRIFT_TURN = 45.0F;
    // How far followers look for their leader
    private static final double FLOCK_RADIUS = 48.0;

    // ANGER
    private static final UniformInt PERSISTENT_ANGER_TIME = TimeUtil.rangeOfSeconds(20, 39);
    // Players carrying cotton closer than this make the crow angry
    public static final double COTTON_DETECTION_RADIUS = 12.0;

    // Crops a wild crow eats before going back to its flock (raiders: see CrowRaidSpawner)
    // for now its less than raiders
    private static final int MIN_WILD_CROPS = 1;
    private static final int MAX_WILD_CROPS = 2;

    protected final AnimationController<CrowEntity> controller = new AnimationController<>(this, "crow_controller", 5, this::crowState);
    protected final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private int remainingPersistentAngerTime;
    @Nullable private UUID persistentAngerTarget;
    // Only one crow swoops at the same target at a time
    private boolean swooping;

    // FLOCK (the flock has the same anchor provided by the leader)
    // Null when this crow is the leader
    @Nullable private UUID leaderUUID;
    @Nullable private CrowEntity leaderCrow;
    // Only meaningful for the leader, followers read it from their leader (and keep a copy in case it disappears)
    @Nullable private Vec3 anchor;
    private float driftDirection;
    private int driftDelay;
    // While a crow of the flock is eating, the leader doesn't move the anchor
    private int driftPause;
    private boolean clockwise;

    // RAIDS
    private boolean raider;
    private boolean leaving;
    private int raidTicks;
    // Ticks until this crow can look for cotton again
    private int eatCooldown;
    // Crops this crow will eat before going back to the flock (or leaving, if it's a raider)
    private int cropsLeft = -1;
    // Crop this crow is going to eat, so two crows don't pick the same one
    @Nullable private BlockPos targetCrop;

    public CrowEntity(EntityType<? extends Animal> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new CrowMoveControl(this);
        this.setNoGravity(true);
        this.driftDirection = this.random.nextFloat() * 360.0F;
        this.driftDelay = Mth.nextInt(this.random, MIN_DRIFT_DELAY, MAX_DRIFT_DELAY);
        this.clockwise = this.random.nextBoolean();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(IS_EATING, false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.FLYING_SPEED, 0.4F)
                .add(Attributes.MOVEMENT_SPEED, 0.2F)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new CrowLeaveGoal(this));
        this.goalSelector.addGoal(1, new CrowSwoopAttackGoal(this));
        this.goalSelector.addGoal(2, new CrowEatCottonGoal(this));
        this.goalSelector.addGoal(3, new CrowCircleFlockGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::isAngryAt));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 20, true, false,
                entity -> !this.leaving && this.level().getDifficulty() != Difficulty.PEACEFUL && entity instanceof Player player && isCloseHorizontally(player, COTTON_DETECTION_RADIUS)
                        && CrowUtil.carriesCotton(player)));
        this.targetSelector.addGoal(4, new ResetUniversalAngerTargetGoal<>(this, false));
    }

    protected <E extends GeoAnimatable> PlayState crowState(AnimationState<E> controller) {
        if (this.isEating()) {
            controller.setAnimation(EATING);
        } else if (this.isFlying()) {
            controller.setAnimation(FLYING);
        } else {
            controller.setAnimation(IDLE);
        }
        return PlayState.CONTINUE;
    }

    public static boolean checkCrowSpawnRules(EntityType<CrowEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        boolean validGround = below.is(BlockTags.ANIMALS_SPAWNABLE_ON) || below.is(BlockTags.LEAVES);
        boolean bright = MobSpawnType.ignoresLightRequirements(spawnType) || level.getRawBrightness(pos, 0) > 8;
        return validGround && bright && level.canSeeSky(pos) && level.getFluidState(pos).isEmpty();
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        // The first crow of the group is the leader, the rest follow it
        if (spawnGroupData instanceof CrowGroupData groupData && groupData.leader.isAlive()) {
            this.setLeader(groupData.leader);
        } else {
            // Crows spawn where they are and fly up to the anchor, high in the sky
            int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING, this.getBlockX(), this.getBlockZ());
            double y = Math.max(this.getY(), height) + Mth.nextInt(this.random, MIN_FLIGHT_HEIGHT, MAX_FLIGHT_HEIGHT);
            this.anchor = new Vec3(this.getX(), y, this.getZ());
            spawnGroupData = new CrowGroupData(this);
        }

        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    public static class CrowGroupData extends AgeableMob.AgeableMobGroupData {
        public final CrowEntity leader;

        public CrowGroupData(CrowEntity leader) {
            super(false);
            this.leader = leader;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        this.addPersistentAngerSaveData(tag);
        if (this.leaderUUID != null) {
            tag.putUUID("FlockLeader", this.leaderUUID);
        }
        if (this.anchor != null) {
            tag.putDouble("AnchorX", this.anchor.x);
            tag.putDouble("AnchorY", this.anchor.y);
            tag.putDouble("AnchorZ", this.anchor.z);
        }
        tag.putFloat("DriftDirection", this.driftDirection);
        tag.putBoolean("Clockwise", this.clockwise);
        tag.putBoolean("Raider", this.raider);
        tag.putBoolean("Leaving", this.leaving);
        tag.putInt("RaidTicks", this.raidTicks);
        tag.putInt("EatCooldown", this.eatCooldown);
        tag.putInt("CropsLeft", this.cropsLeft);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.readPersistentAngerSaveData(this.level(), tag);
        this.leaderUUID = tag.hasUUID("FlockLeader") ? tag.getUUID("FlockLeader") : null;
        if (tag.contains("AnchorX")) {
            this.anchor = new Vec3(tag.getDouble("AnchorX"), tag.getDouble("AnchorY"), tag.getDouble("AnchorZ"));
        }
        this.driftDirection = tag.getFloat("DriftDirection");
        this.clockwise = tag.getBoolean("Clockwise");
        this.raider = tag.getBoolean("Raider");
        this.leaving = tag.getBoolean("Leaving");
        this.raidTicks = tag.getInt("RaidTicks");
        this.eatCooldown = tag.getInt("EatCooldown");
        this.cropsLeft = tag.contains("CropsLeft") ? tag.getInt("CropsLeft") : -1;
        this.setNoGravity(true);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        // Wild crows stay, raiders are just passing by
        return this.raider;
    }

    // ------------------------ FLIGHT ------------------------
    @Override
    public void travel(Vec3 travelVector) {
        // All the movement is decided by CrowMoveControl
        if (this.isControlledByLocalInstance()) {
            this.move(MoverType.SELF, this.getDeltaMovement());
        }
        this.calculateEntityAnimation(false);
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                CrowEntity.this.yHeadRot = CrowEntity.this.yBodyRot;
                CrowEntity.this.yBodyRot = CrowEntity.this.getYRot();
            }
        };
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    /**
     * Steers the velocity towards the wanted position. Unlike FlyingMoveControl, the crow
     * keeps its speed between ticks, so it flies in smooth arcs (like phantoms).
     * When there is nothing to do it slows down and hovers.
     */
    public static class CrowMoveControl extends MoveControl {
        // How fast the velocity turns towards the desired one (0-1)
        private static final double STEERING = 0.15;

        public CrowMoveControl(Mob mob) {
            super(mob);
        }

        @Override
        public void tick() {
            Vec3 velocity = this.mob.getDeltaMovement();
            if (this.operation != Operation.MOVE_TO) {
                this.mob.setDeltaMovement(velocity.scale(0.8));
                return;
            }
            // Like FlyingMoveControl, the goal has to ask for the position every tick
            this.operation = Operation.WAIT;

            Vec3 toTarget = new Vec3(this.wantedX - this.mob.getX(), this.wantedY - this.mob.getY(), this.wantedZ - this.mob.getZ());
            double distance = toTarget.length();
            if (distance < 1.0E-3) {
                this.mob.setDeltaMovement(velocity.scale(0.5));
                return;
            }

            double speed = this.speedModifier * this.mob.getAttributeValue(Attributes.FLYING_SPEED);
            // Slows down when close, so it can stop over a point
            speed = Math.min(speed, distance * 0.35);
            Vec3 desired = toTarget.scale(speed / distance);
            // Something in the way, go up
            if (this.mob.horizontalCollision) {
                desired = desired.add(0, 0.25, 0);
            }
            velocity = velocity.add(desired.subtract(velocity).scale(STEERING));
            this.mob.setDeltaMovement(velocity);

            if (velocity.horizontalDistanceSqr() > 1.0E-4) {
                float yaw = (float) (Mth.atan2(velocity.z, velocity.x) * Mth.RAD_TO_DEG) - 90.0F;
                this.mob.setYRot(this.rotlerp(this.mob.getYRot(), yaw, 20.0F));
                this.mob.yBodyRot = this.mob.getYRot();
            }
        }
    }

    // ------------------------

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level() instanceof ServerLevel serverLevel) {
            if (this.isLeader()) {
                tickAnchor(serverLevel);
            }
            if (this.eatCooldown > 0) this.eatCooldown--;
            // Raiders give up after a while if they can't find anything to eat
            if (this.raider && !this.leaving && !this.isEating()) {
                this.raidTicks++;
            }
            if (this.isAngry() && serverLevel.getDifficulty() == Difficulty.PEACEFUL) {
                this.stopBeingAngry();
            }
            // false: the anger runs out even while chasing a player. Cotton keeps the anger going
            this.updatePersistentAnger(serverLevel, false);
        }
    }

    private void tickAnchor(ServerLevel level) {
        if (this.anchor == null) {
            this.anchor = this.position();
        }
        // Raiders stay over the field
        if (this.raider) return;

        if (this.driftPause > 0) {
            this.driftPause--;
            return;
        }
        if (--this.driftDelay > 0) return;
        this.driftDelay = Mth.nextInt(this.random, MIN_DRIFT_DELAY, MAX_DRIFT_DELAY);

        this.driftDirection += Mth.randomBetween(this.random, -MAX_DRIFT_TURN, MAX_DRIFT_TURN);
        int distance = Mth.nextInt(this.random, MIN_DRIFT_DISTANCE, MAX_DRIFT_DISTANCE);
        double x = this.anchor.x - Mth.sin(this.driftDirection * Mth.DEG_TO_RAD) * distance;
        double z = this.anchor.z + Mth.cos(this.driftDirection * Mth.DEG_TO_RAD) * distance;
        BlockPos column = BlockPos.containing(x, this.anchor.y, z);

        // Never load chunks just to move the anchor
        if (!level.isLoaded(column)) {
            this.driftDirection += 180.0F;
            return;
        }
        int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
        // Turn around before reaching the sea
        if (level.getFluidState(new BlockPos(column.getX(), height - 1, column.getZ())).is(FluidTags.WATER)) {
            this.driftDirection += 180.0F;
            return;
        }
        this.anchor = new Vec3(x, height + Mth.nextInt(this.random, MIN_FLIGHT_HEIGHT, MAX_FLIGHT_HEIGHT), z);
    }

    public boolean isLeader() {
        return this.leaderUUID == null;
    }

    public void setLeader(@Nullable CrowEntity leader) {
        this.leaderCrow = leader;
        this.leaderUUID = leader == null ? null : leader.getUUID();
        if (leader != null) {
            this.clockwise = leader.clockwise;
            this.raider = leader.raider;
            this.anchor = leader.anchor;
        }
    }

    @Nullable
    public CrowEntity getLeader() {
        if (this.leaderUUID == null) return null;
        if (this.leaderCrow != null && this.leaderCrow.isAlive() && this.leaderCrow.getUUID().equals(this.leaderUUID)) {
            return this.leaderCrow;
        }
        this.leaderCrow = null;

        // only try once a second
        if (this.tickCount % 20 == this.getId() % 20 && this.level() instanceof ServerLevel serverLevel) {
            if (serverLevel.getEntity(this.leaderUUID) instanceof CrowEntity leader && leader.isAlive()
                    && leader.distanceToSqr(this) < FLOCK_RADIUS * FLOCK_RADIUS) {
                this.leaderCrow = leader;
            } else {
                becomeLeader();
            }
        }
        return this.leaderCrow;
    }

    // If the old leader is gone
    private void becomeLeader() {
        UUID oldLeader = this.leaderUUID;
        this.leaderUUID = null;
        this.leaderCrow = null;
        if (this.anchor == null) this.anchor = this.position();
        for (CrowEntity crow : this.level().getEntitiesOfClass(CrowEntity.class, this.getBoundingBox().inflate(FLOCK_RADIUS))) {
            if (crow != this && oldLeader != null && oldLeader.equals(crow.leaderUUID)) {
                crow.setLeader(this);
            }
        }
    }

    public Vec3 getFlockAnchor() {
        CrowEntity leader = this.getLeader();
        if (leader != null && leader.anchor != null) {
            this.anchor = leader.anchor;
        }
        if (this.anchor == null) {
            this.anchor = this.position();
        }
        return this.anchor;
    }

    public void setFlockAnchor(Vec3 anchor) {
        this.anchor = anchor;
    }

    // Called by flock members while they eat, so the leader doesn't fly away
    public void pauseFlockDrift(int ticks) {
        CrowEntity leader = this.isLeader() ? this : this.getLeader();
        if (leader != null) {
            leader.driftPause = Math.max(leader.driftPause, ticks);
        }
    }

    public boolean isClockwise() {
        return this.clockwise;
    }

    public boolean isCloseHorizontally(Entity entity, double radius) {
        double dx = entity.getX() - this.getX();
        double dz = entity.getZ() - this.getZ();
        return dx * dx + dz * dz <= radius * radius;
    }

    public boolean isRaider() {
        return this.raider;
    }

    public void setRaider(boolean raider) {
        this.raider = raider;
    }

    public boolean isLeaving() {
        return this.leaving;
    }

    public void setLeaving(boolean leaving) {
        this.leaving = leaving;
        if (leaving) {
            this.setEating(false);
        }
    }

    @Nullable
    public BlockPos getTargetCrop() {
        return this.targetCrop;
    }

    public void setTargetCrop(@Nullable BlockPos targetCrop) {
        this.targetCrop = targetCrop;
    }

    public int getRaidTicks() {
        return this.raidTicks;
    }

    public int getEatCooldown() {
        return this.eatCooldown;
    }

    public void setEatCooldown(int eatCooldown) {
        this.eatCooldown = eatCooldown;
    }

    public int getCropsLeft() {
        if (this.cropsLeft < 0) {
            this.cropsLeft = this.raider
                    ? Mth.nextInt(this.random, CrowRaidSpawner.MIN_RAIDER_CROPS, CrowRaidSpawner.MAX_RAIDER_CROPS)
                    : Mth.nextInt(this.random, MIN_WILD_CROPS, MAX_WILD_CROPS);
        }
        return this.cropsLeft;
    }

    public void setCropsLeft(int cropsLeft) {
        this.cropsLeft = cropsLeft;
    }

    public boolean isSwooping() {
        return this.swooping;
    }

    public void setSwooping(boolean swooping) {
        this.swooping = swooping;
    }

    @Override
    public boolean isFlying() {
        return !this.onGround();
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public int getRemainingPersistentAngerTime() {
        return this.remainingPersistentAngerTime;
    }

    @Override
    public void setRemainingPersistentAngerTime(int time) {
        this.remainingPersistentAngerTime = time;
    }

    @Override
    public @Nullable UUID getPersistentAngerTarget() {
        return this.persistentAngerTarget;
    }

    @Override
    public void setPersistentAngerTarget(@Nullable UUID target) {
        this.persistentAngerTarget = target;
    }

    @Override
    public void startPersistentAngerTimer() {
        this.setRemainingPersistentAngerTime(PERSISTENT_ANGER_TIME.sample(this.random));
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return ModSounds.CROW_AMBIENT.get();
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.CROW_HURT.get();
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return ModSounds.CROW_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 1.5F;
    }

    @Override
    public boolean isFood(ItemStack itemStack) {
        return false;
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel serverLevel, AgeableMob ageableMob) {
        return null;
    }

    public boolean isEating() {
        return this.entityData.get(IS_EATING);
    }

    public void setEating(boolean eating) {
        this.entityData.set(IS_EATING, eating);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
