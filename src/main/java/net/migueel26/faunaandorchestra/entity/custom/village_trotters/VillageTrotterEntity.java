package net.migueel26.faunaandorchestra.entity.custom.village_trotters;

import net.migueel26.faunaandorchestra.entity.goals.FaunaRandomLookAroundGoal;
import net.migueel26.faunaandorchestra.item.ModItems;
import net.migueel26.faunaandorchestra.mixins.client.accessors.ClientLevelAccessor;
import net.migueel26.faunaandorchestra.util.EntityUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;

public class VillageTrotterEntity extends AgeableMob implements GeoEntity {
    // ENTITY DATA
    protected static final EntityDataAccessor<Optional<UUID>> CORNELIUS_UUID = SynchedEntityData.defineId(VillageTrotterEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    protected static final EntityDataAccessor<Boolean> IS_PLAYING = SynchedEntityData.defineId(VillageTrotterEntity.class, EntityDataSerializers.BOOLEAN);
    protected static final EntityDataAccessor<Integer> VILLAGE_TROTTER_TYPE = SynchedEntityData.defineId(VillageTrotterEntity.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Boolean> MOVABLE = SynchedEntityData.defineId(VillageTrotterEntity.class, EntityDataSerializers.BOOLEAN);
    // The penguin is the only one that can be given a flute, so it has to be tracked
    protected static final EntityDataAccessor<Boolean> HAS_INSTRUMENT = SynchedEntityData.defineId(VillageTrotterEntity.class, EntityDataSerializers.BOOLEAN);

    // ANIMATION
    protected static final RawAnimation IDLE = RawAnimation.begin().thenPlay("idle_instrument");
    protected static final RawAnimation PLAYING = RawAnimation.begin().thenPlay("playing");
    protected static final RawAnimation IDLE_PENGUIN = RawAnimation.begin().thenPlay("idle");
    protected static final RawAnimation WAVE = RawAnimation.begin().thenPlay("wave");
    // Walking, each model has its own
    protected static final RawAnimation WALK_MANTIS = RawAnimation.begin().thenPlay("walk_violin");
    protected static final RawAnimation WALK_RED_PANDA = RawAnimation.begin().thenPlay("walking_keytar");
    protected static final RawAnimation WALK_PENGUIN = RawAnimation.begin().thenPlay("waddle");
    protected static final RawAnimation WALK_PENGUIN_FLUTE = RawAnimation.begin().thenPlay("waddle_flute");
    protected static final RawAnimation FLY_MACAW = RawAnimation.begin().thenPlay("flying_double_bass");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    protected final AnimationController<VillageTrotterEntity> controller = new AnimationController<>(this, "village_trotter_controller", 5, this::musicianState)
            .triggerableAnim("wave", WAVE);

    public VillageTrotterEntity(EntityType<? extends AgeableMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CORNELIUS_UUID, Optional.empty());
        builder.define(IS_PLAYING, false);
        builder.define(VILLAGE_TROTTER_TYPE, 0);
        builder.define(HAS_INSTRUMENT, true);
        builder.define(MOVABLE, false);
    }

    private <E extends GeoAnimatable> PlayState musicianState(AnimationState<E> state) {
        if (this.isPlaying()) {
            state.getController().setAnimation(PLAYING);
        } else if (state.isMoving()) {
            state.getController().setAnimation(switch (getVillageTrotterType()) {
                case MANTIS -> WALK_MANTIS;
                case RED_PANDA -> WALK_RED_PANDA;
                case PENGUIN -> hasInstrument() ? WALK_PENGUIN_FLUTE : WALK_PENGUIN;
                case MACAW -> FLY_MACAW;
            });
        } else if (this.isPenguin() && !this.hasInstrument()) {
            state.getController().setAnimation(IDLE_PENGUIN);
        } else {
            state.getController().setAnimation(IDLE);
        }
        return PlayState.CONTINUE;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return switch (getVillageTrotterType()) {
            case MANTIS -> EntityDimensions.scalable(1.0F, 2.25F);
            case PENGUIN -> EntityDimensions.scalable(0.75F, 1.0F);
            case RED_PANDA -> EntityDimensions.scalable(0.75F, 1.0F);
            case MACAW -> EntityDimensions.scalable(1.0F, 2.75F);
        };
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);

        if (VILLAGE_TROTTER_TYPE.equals(key)) {
            // Runs on both sides, so the client also gets the new hitbox
            refreshDimensions();

            // The controller keeps the animation baked from the previous model until it is reset
            if (level().isClientSide()) {
                controller.forceAnimationReset();
            }
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(2, new FaunaRandomLookAroundGoal(this, () -> !isPlaying()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);

        this.setPlaying(compound.getBoolean("IsPlaying"));
        this.setVillageTrotterType(compound.getInt("VillageTrotterType"));
        this.entityData.set(MOVABLE, compound.getBoolean("Movable"));
        if (compound.hasUUID("CorneliusUUID")) {
            this.setCornelius(compound.getUUID("CorneliusUUID"));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);

        if (this.getCorneliusUUID() != null) {
            compound.putUUID("CorneliusUUID", this.getCorneliusUUID());
        }
        compound.putBoolean("IsPlaying", this.isPlaying());
        compound.putInt("VillageTrotterType", this.getVillageTrotterType().getId());
        compound.putBoolean("Movable", this.entityData.get(MOVABLE));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        // Interacting with the band also keeps Cornelius around
        if (!level().isClientSide() && getCorneliusUUID() != null) {
            Cornelius cornelius = getCornelius();
            if (cornelius != null) {
                cornelius.resetDespawnDelay();
            }
        }

        if (this.isPenguin()) {
            this.getLookControl().setLookAt(player);

            if (getCorneliusUUID() != null &&
                    getCornelius().getVillageTrotterQuestPhase() == Cornelius.VillageTrotterQuestPhase.STARTED) {
                if (player.getMainHandItem().is(ModItems.FLUTE.get())) {
                    if (!level().isClientSide() && !getCornelius().isTalking((ServerPlayer) player)) {
                        // Take the flute from the player
                        player.getMainHandItem().shrink(1);

                        // Update Cornelius
                        getCornelius().fluteGiven(player);

                        // Update instrument and animate
                        setHasInstrument(true);
                        this.wave();

                        EntityUtil.showStars(this, (ServerLevel) level());
                    }
                    return InteractionResult.SUCCESS;
                } else {
                    if (!level().isClientSide()) {
                        player.displayClientMessage(Component.translatable("text.faunaandorchestra.need_flute"), true);
                    }
                    return InteractionResult.SUCCESS;
                }
            }
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide() && source.getEntity() instanceof Player player) {
            Cornelius cornelius = getCorneliusUUID() != null ? getCornelius() : null;
            if (cornelius != null) {
                // The whole band leaves with Cornelius
                cornelius.hurtByPlayer(player);
            } else if (!isRemoved()) {
                // Without Cornelius there is nobody to lead them away, so it just vanishes
                player.displayClientMessage(Component.translatable(Cornelius.RESOURCE + "_hurt"), false);
                ((ServerLevel) level()).sendParticles(ParticleTypes.POOF, getX(), getY(), getZ(), 30, 0.1, 0.5, 0.1, 0.3);
                remove(Entity.RemovalReason.DISCARDED);
                return false;
            }
        }
        return super.hurt(source, amount);
    }

    public static AttributeSupplier.Builder createMusicianAttributes() {
        return Animal.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 1000d)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 24D);
    }

    @Override
    public void checkDespawn() {

    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (isMovable()) {
            super.knockback(strength, x, z);
        }
    }

    @Override
    public boolean isPushable() {
        return isMovable() && super.isPushable();
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    public void wave() {
        if (this.isPenguin()) {
            triggerAnim("village_trotter_controller", "wave");
        }
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel serverLevel, AgeableMob ageableMob) {
        return null;
    }

    public void setCornelius(Cornelius cornelius) {
        setCornelius(cornelius.getUUID());
    }

    public void setCornelius(@Nullable UUID uuid) {
        this.entityData.set(CORNELIUS_UUID, Optional.ofNullable(uuid));
    }

    public Cornelius getCornelius() {
        if (!level().isClientSide() && level() instanceof ServerLevel serverLevel) {
            return (Cornelius) serverLevel.getEntity(getCorneliusUUID());
        } else {
            return (Cornelius) ((ClientLevelAccessor) level()).callGetEntities().get(getCorneliusUUID());
        }
    }

    public UUID getCorneliusUUID() {
        return this.entityData.get(CORNELIUS_UUID).orElse(null);
    }

    public void setPlaying(boolean isPlaying) {
        this.entityData.set(IS_PLAYING, isPlaying);
    }

    public boolean isPlaying() {
        return this.entityData.get(IS_PLAYING);
    }

    public VillageTrotter getVillageTrotterType() {
        return VillageTrotter.byId(this.entityData.get(VILLAGE_TROTTER_TYPE));
    }

    public boolean isPenguin() {
        return getVillageTrotterType() == VillageTrotter.PENGUIN;
    }

    public void setVillageTrotterType(VillageTrotter villageTrotterType) {
        setVillageTrotterType(villageTrotterType.getId());

        setHasInstrument(villageTrotterType != VillageTrotter.PENGUIN);
    }

    public boolean hasInstrument() {
        return this.entityData.get(HAS_INSTRUMENT);
    }

    public void setHasInstrument(boolean hasInstrument) {
        this.entityData.set(HAS_INSTRUMENT, hasInstrument);
    }

    public void setVillageTrotterType(int id) {
        this.entityData.set(VILLAGE_TROTTER_TYPE, id);
    }

    public void setMovable(boolean movable) {
        this.entityData.set(MOVABLE, movable);
    }

    public boolean isMovable() {
        return this.entityData.get(MOVABLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(controller);
    }

    public enum VillageTrotter {
        MANTIS(0),
        RED_PANDA(1),
        MACAW(2),
        PENGUIN(3);

        private static final VillageTrotter[] BY_ID = Arrays.stream(values()).sorted(
                Comparator.comparingInt(VillageTrotter::getId)).toArray(VillageTrotter[]::new);
        private final int id;

        VillageTrotter(int id) {
            this.id = id;
        }

        public int getId() {
            return id;
        }

        public static VillageTrotter byId(int id) {
            return BY_ID[id % BY_ID.length];
        }
    }
}
