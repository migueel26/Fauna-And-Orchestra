package net.migueel26.faunaandorchestra.entity.custom.village_trotters;

import net.migueel26.faunaandorchestra.dialogue.Conversation;
import net.migueel26.faunaandorchestra.FaunaAndOrchestra;
import net.migueel26.faunaandorchestra.dialogue.DialogueManager;
import net.migueel26.faunaandorchestra.dialogue.GreetedPlayers;
import net.migueel26.faunaandorchestra.entity.custom.TravellingMusician;
import net.migueel26.faunaandorchestra.entity.custom.jazzy_dammys.DanB;
import net.migueel26.faunaandorchestra.entity.goals.CorneliusFindVillageTrottersGoal;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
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
        this.goalSelector.addGoal(1, new CorneliusFindVillageTrottersGoal(this));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);

        for (int i = 0; i < villageTrotters.length; i++) {
            villageTrotters[i] = compound.hasUUID("VillageTrotter" + i) ? compound.getUUID("VillageTrotter" + i) : null;
        }

        setVillageTrotterQuestPhase(VillageTrotterQuestPhase.byId(compound.getInt("QuestPhase")));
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
    }

    public void setVillageTrotter(VillageTrotterEntity.VillageTrotter type, @Nullable UUID uuid) {
        villageTrotters[type.getId()] = uuid;
    }

    @Nullable
    public UUID getVillageTrotter(VillageTrotterEntity.VillageTrotter type) {
        return villageTrotters[type.getId()];
    }

    public UUID[] getVillageTrotters() {
        return villageTrotters;
    }

    public boolean hasVillageTrotters() {
        return Arrays.stream(villageTrotters).anyMatch(Objects::nonNull);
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
        // First we show the dialogue
        InteractionResult result = interactAndTalk(player);
        this.getLookControl().setLookAt(player);

        // We update the state of the quest
        if (!level().isClientSide()) {
            if (getVillageTrotterQuestPhase() == VillageTrotterQuestPhase.NOT_STARTED) {
                setVillageTrotterQuestPhase(VillageTrotterQuestPhase.STARTED);
            }
        }

        return result;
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
            return Conversation.of(Component.translatable(RESOURCE + "1a"),
                    Component.translatable(RESOURCE + "1b"),
                    Component.translatable(RESOURCE + "1c"));
        } else if (getVillageTrotterQuestPhase() == VillageTrotterQuestPhase.STARTED) {
            return Conversation.of(Component.translatable(RESOURCE + "1c"));
        } else if (getVillageTrotterQuestPhase() == VillageTrotterQuestPhase.FLUTE_GIVEN) {
            return Conversation.of(Component.translatable(RESOURCE + "2a"),
                    Component.translatable(RESOURCE + "2b"));
        } else {
            return Conversation.of(Component.translatable(RESOURCE + "3"));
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
        QUEST_FINISHED(3);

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
