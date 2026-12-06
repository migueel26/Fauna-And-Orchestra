package net.migueel26.faunaandorchestra.entity.custom.village_trotters;

import net.migueel26.faunaandorchestra.advancements.ModAdvancements;
import net.migueel26.faunaandorchestra.dialogue.Conversation;
import net.migueel26.faunaandorchestra.FaunaAndOrchestra;
import net.migueel26.faunaandorchestra.dialogue.DialogueLine;
import net.migueel26.faunaandorchestra.dialogue.DialogueManager;
import net.migueel26.faunaandorchestra.dialogue.GreetedPlayers;
import net.migueel26.faunaandorchestra.entity.custom.TravellingMusician;
import net.migueel26.faunaandorchestra.entity.goals.CorneliusFindVillageTrottersGoal;
import net.migueel26.faunaandorchestra.entity.goals.CorneliusLeaveGoal;
import net.migueel26.faunaandorchestra.item.ModItems;
import net.migueel26.faunaandorchestra.networking.StartAmbientMusicS2CPayload;
import net.migueel26.faunaandorchestra.networking.StopMusicS2CPayload;
import net.migueel26.faunaandorchestra.screen.custom.CorneliusMenu;
import net.migueel26.faunaandorchestra.util.EntityUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Cornelius extends TravellingMusician implements GeoEntity {
    // ANIMATION
    private static final RawAnimation CONDUCTING = RawAnimation.begin().thenPlay("conducting");
    private static final RawAnimation WALK = RawAnimation.begin().thenPlay("walk");
    private static final RawAnimation IDLE = RawAnimation.begin().thenPlay("holding_baton");
    protected final AnimationController<Cornelius> corneliusController = new AnimationController<>(this, "cornelius_controller", 5, this::corneliusState);
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    // TALKABLE
    public static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(FaunaAndOrchestra.MOD_ID, "textures/gui/entity/cornelius_icon.png");
    public static final String RESOURCE = "dialogue.faunaandorchestra.cornelius";
    private final GreetedPlayers greetedPlayers = new GreetedPlayers();

    // MUSIC
    protected List<Player> playersListening = new ArrayList<>();
    private int nearbyPlayersSearchDelay = 0;

    // VILLAGE TROTTERS
    private final UUID[] villageTrotters = new UUID[VillageTrotterEntity.VillageTrotter.values().length];
    protected static final EntityDataAccessor<Integer> QUEST_PHASE = SynchedEntityData.defineId(Cornelius.class, EntityDataSerializers.INT);

    // LEAVING
    // 2 days, it only counts down if he was spawned by CorneliusBandSpawner (0 = never leaves)
    public static final int DESPAWN_DELAY = 48000;
    private int despawnDelay = 0;
    private boolean leaving = false;
    @Nullable
    private Vec3 leaveAwayFrom = null;

    public Cornelius(EntityType<? extends AgeableMob> entityType, Level level) {
        super(entityType, level);

        this.setCustomName(Component.translatable("entity.faunaandorchestra.cornelius"));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);

        builder.define(QUEST_PHASE, VillageTrotterQuestPhase.NOT_STARTED.getId());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(0, new CorneliusLeaveGoal(this));
        this.goalSelector.addGoal(1, new CorneliusFindVillageTrottersGoal(this));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 10.0F));
    }

    private <E extends GeoAnimatable> PlayState corneliusState(AnimationState<E> state) {
        if (state.isMoving()) {
            state.getController().setAnimation(WALK);
        } else if (isPlaying()) {
            state.getController().setAnimation(CONDUCTING);
        } else {
            state.getController().setAnimation(IDLE);
        }
        return PlayState.CONTINUE;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide()) {
            resetDespawnDelay();
        }

        // Skip if the quest is finished or they are leaving
        if (getVillageTrotterQuestPhase() == VillageTrotterQuestPhase.QUEST_FINISHED || leaving) {
            return InteractionResult.PASS;
        }

        // Once he has finished talking about the new song, clicking him asks for the player's opinion
        InteractionResult result;
        if (player instanceof ServerPlayer serverPlayer
                && getVillageTrotterQuestPhase() == VillageTrotterQuestPhase.FLUTE_GIVEN
                && !isTalking(serverPlayer)) {
            openRatingMenu(serverPlayer);
            result = InteractionResult.SUCCESS;
        } else {
            // Otherwise we show the dialogue
            result = interactAndTalk(player);
        }

        if (!isPlaying()) {
            this.getLookControl().setLookAt(player);
        }

        // We update the state of the quest
        if (!level().isClientSide()) {
            if (getVillageTrotterQuestPhase() == VillageTrotterQuestPhase.NOT_STARTED) {
                setVillageTrotterQuestPhase(VillageTrotterQuestPhase.STARTED);
            }
        }

        return result;
    }

    @Override
    public void tick() {
        if (isPlaying() && !level().isClientSide()) {
            if (nearbyPlayersSearchDelay < 60) {
                nearbyPlayersSearchDelay++;
                playersListening = new ArrayList<>();
            } else {
                List<Player> nearbyPlayers = this.level().getEntitiesOfClass(
                        Player.class, this.getBoundingBox().inflate(32.0, 32.0, 32.0), EntitySelector.LIVING_ENTITY_STILL_ALIVE);

                List<Player> newPlayers = new ArrayList<>(nearbyPlayers);
                List<Player> exitPlayers = new ArrayList<>(playersListening);
                exitPlayers.removeAll(nearbyPlayers);
                newPlayers.removeAll(playersListening);

                for (Player player : newPlayers) {
                    PacketDistributor.sendToPlayer((ServerPlayer) player, new StartAmbientMusicS2CPayload(this.uuid));
                    //ModAdvancements.MEET_RINGTAILS.get().trigger((ServerPlayer) player);
                }

                for (Player player : exitPlayers) {
                    PacketDistributor.sendToPlayer((ServerPlayer) player, new StopMusicS2CPayload(this.uuid));
                }

                playersListening = nearbyPlayers;
            }
        } else {
            playersListening = new ArrayList<>();
            this.nearbyPlayersSearchDelay = 0;
        }

        super.tick();
    }

    @Override
    public void aiStep() {
        if (!level().isClientSide()) {
            maybeLeave();
        }
        super.aiStep();
    }

    private void maybeLeave() {
        // If nobody talks to the band for a while, they walk away
        if (despawnDelay > 0 && --despawnDelay == 0 && !leaving) {
            setPlaying(false);
            getVillageTrotterEntities().forEach(trotter -> trotter.setPlaying(false));

            leaving = true;
            Player nearestPlayer = level().getNearestPlayer(this, 32.0);
            leaveAwayFrom = nearestPlayer != null ? nearestPlayer.position() : null;
        }
    }

    public void setDespawnDelay(int despawnDelay) {
        this.despawnDelay = despawnDelay;
    }

    // Called when the player interacts with him or the village trotters, so they don't leave in the middle of the quest
    public void resetDespawnDelay() {
        if (despawnDelay > 0) {
            despawnDelay = DESPAWN_DELAY;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide() && source.getEntity() instanceof Player player) {
            hurtByPlayer(player);
        }
        return super.hurt(source, amount);
    }

    public void hurtByPlayer(Player player) {
        if (leaving) return;

        DialogueManager.end((ServerPlayer) player);
        DialogueManager.start((ServerPlayer) player, this, DialogueLine.of(this, Component.translatable(Cornelius.RESOURCE + "_hurt")));

        setPlaying(false);
        getVillageTrotterEntities().forEach(trotter -> trotter.setPlaying(false));

        leaving = true;
        leaveAwayFrom = player.position();
    }

    @Override
    public void onDialogueFinished(ServerPlayer player) {
        // Once the final dialogue is over, the band walks away
        if (getVillageTrotterQuestPhase() == VillageTrotterQuestPhase.QUEST_FINISHED && !leaving) {
            leaving = true;
            leaveAwayFrom = player.position();
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);

        for (int i = 0; i < villageTrotters.length; i++) {
            villageTrotters[i] = compound.hasUUID("VillageTrotter" + i) ? compound.getUUID("VillageTrotter" + i) : null;
        }

        this.setVillageTrotterQuestPhase(VillageTrotterQuestPhase.byId(compound.getInt("QuestPhase")));
        this.setPlaying(compound.getBoolean("IsPlaying"));
        this.leaving = compound.getBoolean("Leaving");
        this.despawnDelay = compound.getInt("DespawnDelay");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);

        for (int i = 0; i < villageTrotters.length; i++) {
            if (villageTrotters[i] != null) {
                compound.putUUID("VillageTrotter" + i, villageTrotters[i]);
            }
        }

        compound.putInt("QuestPhase", getVillageTrotterQuestPhase().getId());
        compound.putBoolean("IsPlaying", isPlaying());
        compound.putBoolean("Leaving", leaving);
        compound.putInt("DespawnDelay", despawnDelay);
    }

    public void fluteGiven(Player player) {
        // Starts playing music
        setPlaying(true);

        List<VillageTrotterEntity> villageTrotterEntities = getVillageTrotterEntities();

        // Set all entities playing
        villageTrotterEntities.forEach(villageTroterEntity -> villageTroterEntity.setPlaying(true));

        // We also make it look at the band centroid
        this.getLookControl().setLookAt(EntityUtil.getCentroid(villageTrotterEntities));

        // Update Cornelius
        this.setVillageTrotterQuestPhase(Cornelius.VillageTrotterQuestPhase.FLUTE_GIVEN);
        this.talkTo((ServerPlayer) player);

    }

    public void startLeaving(Player player) {
        // Stops playing music
        setPlaying(false);

        List<VillageTrotterEntity> villageTrotterEntities = getVillageTrotterEntities();

        // Set all entities playing
        villageTrotterEntities.forEach(villageTroterEntity -> villageTroterEntity.setPlaying(false));

        // We also make it look at the player
        this.getLookControl().setLookAt(player);
        this.lookAt(player, 360.0F, 360.0F);
        this.setYBodyRot(this.getYRot());
        this.setYHeadRot(this.getYRot());

        // Throws the Bach Air sheet music at the player
        BehaviorUtils.throwItem(this, new ItemStack(ModItems.BACH_AIR_SHEET_MUSIC.get()), player.position().add(0.0, 1.0, 0.0));

        // We update Cornelius
        EntityUtil.showStars(this, (ServerLevel) level());
        this.setVillageTrotterQuestPhase(Cornelius.VillageTrotterQuestPhase.QUEST_FINISHED);
        this.talkTo((ServerPlayer) player);

        // Advancement
        ModAdvancements.CORNELIUS_QUEST.get().trigger((ServerPlayer) player);
    }

    public void openRatingMenu(Player player) {
        if (!this.level().isClientSide()) {
            ((ServerPlayer) player).openMenu(new SimpleMenuProvider((id, playerInventory, playerEntity) ->
                    new CorneliusMenu(id, playerInventory, this), this.getDisplayName()), buf -> {
                buf.writeUUID(getUUID());
            });
        }
    }

    public void setVillageTrotter(VillageTrotterEntity.VillageTrotter type, @Nullable UUID uuid) {
        villageTrotters[type.getId()] = uuid;
    }

    @Nullable
    public UUID getVillageTrotter(VillageTrotterEntity.VillageTrotter type) {
        return villageTrotters[type.getId()];
    }

    private VillageTrotterEntity getVillageTrotter(UUID uuid) {
        if (uuid != null) {
            if (((ServerLevel) level()).getEntity(uuid) instanceof VillageTrotterEntity trotter) {
                return trotter;
            }
        }
        return null;
    }

    public List<VillageTrotterEntity> getVillageTrotterEntities() {
        return new ArrayList<>(
                Arrays.stream(villageTrotters)
                        .map(this::getVillageTrotter)
                        .filter(Objects::nonNull)
                        .toList()
        );
    }

    public boolean isLeaving() {
        return leaving;
    }

    @Nullable
    public Vec3 getLeaveAwayFrom() {
        return leaveAwayFrom;
    }

    public UUID[] getVillageTrotters() {
        return villageTrotters;
    }

    public boolean hasVillageTrotters() {
        return Arrays.stream(villageTrotters).anyMatch(Objects::nonNull);
    }

    @Override
    public ResourceLocation getIcon() {
        return ICON;
    }

    @Override
    public Conversation chooseDialogue(ServerPlayer player) {
        boolean goodMorning = greetedPlayers.greet(player);

        if (goodMorning && getVillageTrotterQuestPhase() == VillageTrotterQuestPhase.NOT_STARTED) {
            return Conversation.of(Component.translatable(RESOURCE + "0"));
        } else if (getVillageTrotterQuestPhase() == VillageTrotterQuestPhase.NOT_STARTED) {
            return Conversation.of(
                    Component.translatable(RESOURCE + "1a"),
                    Component.translatable(RESOURCE + "1b"),
                    Component.translatable(RESOURCE + "1c")
            );
        } else if (getVillageTrotterQuestPhase() == VillageTrotterQuestPhase.STARTED) {
            return Conversation.of(Component.translatable(RESOURCE + "1c"));
        } else if (getVillageTrotterQuestPhase() == VillageTrotterQuestPhase.FLUTE_GIVEN) {
            return Conversation.of(
                    Component.translatable(RESOURCE + "2a"),
                    Component.translatable(RESOURCE + "2b")
            );
        } else if (getVillageTrotterQuestPhase() == VillageTrotterQuestPhase.QUEST_FINISHED) {
            // The rating is saved inside the persisted tag (see ServerPayloadHandler)
            CompoundTag data = player.getPersistentData().getCompound(ServerPlayer.PERSISTED_NBT_TAG);
            String rating = data.getInt("corneliusRating") <= 2 ? "a" : "b";
            return Conversation.of(
                    Component.translatable(RESOURCE + "3a"),
                    Component.translatable(RESOURCE + "3b" + rating),
                    Component.translatable(RESOURCE + "3c")
            );
        } else {
            return Conversation.of(Component.translatable(RESOURCE + "4"));
        }
    }

    @Override
    public boolean greetWhenNearby(ServerPlayer player) {
        // He greets on his own only once, then only by clicking
        return !greetedPlayers.hasGreeted(player) &&
                getVillageTrotterQuestPhase() == VillageTrotterQuestPhase.NOT_STARTED;
    }

    public VillageTrotterQuestPhase getVillageTrotterQuestPhase() {
        return VillageTrotterQuestPhase.byId(this.entityData.get(QUEST_PHASE));
    }

    public void setVillageTrotterQuestPhase(VillageTrotterQuestPhase phase) {
        this.entityData.set(QUEST_PHASE, phase.getId());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(corneliusController);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    public enum VillageTrotterQuestPhase {
        NOT_STARTED(0),
        STARTED(1),
        FLUTE_GIVEN(2),
        QUEST_FINISHED(3),
        RANDOM_ENCOUNTER(4);

        private final int id;

        VillageTrotterQuestPhase(int id) {
            this.id = id;
        }

        public int getId() {
            return id;
        }

        public static VillageTrotterQuestPhase byId(int id) {
            for (VillageTrotterQuestPhase phase : values()) {
                if (phase.getId() == id) {
                    return phase;
                }
            }
            return NOT_STARTED; // Default to NOT_STARTED if not found
        }
    }
}
