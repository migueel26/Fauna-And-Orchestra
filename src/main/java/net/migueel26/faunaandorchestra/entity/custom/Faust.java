package net.migueel26.faunaandorchestra.entity.custom;

import net.migueel26.faunaandorchestra.dialogue.Conversation;
import net.migueel26.faunaandorchestra.FaunaAndOrchestra;
import net.migueel26.faunaandorchestra.advancements.ModAdvancements;
import net.migueel26.faunaandorchestra.dialogue.DialogueIcon;
import net.migueel26.faunaandorchestra.dialogue.DialogueLine;
import net.migueel26.faunaandorchestra.dialogue.DialogueManager;
import net.migueel26.faunaandorchestra.dialogue.GreetedPlayers;
import net.migueel26.faunaandorchestra.entity.goals.FaustFindOrionGoal;
import net.migueel26.faunaandorchestra.entity.goals.RingtailsRunAwayGoal;
import net.migueel26.faunaandorchestra.networking.*;
import net.migueel26.faunaandorchestra.util.ModSavedData;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.*;

public class Faust extends TravellingMusician implements GeoEntity {
    private static final RawAnimation PLAYING = RawAnimation.begin().thenPlay("playing");
    private static final RawAnimation WALK = RawAnimation.begin().thenPlay("walk");
    private static final RawAnimation IDLE = RawAnimation.begin().thenPlay("idle");
    public static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(FaunaAndOrchestra.MOD_ID, "textures/gui/entity/faust_icon.png");
    public static final int COOL_CONFIDENCE = 35;
    public static final int DEFAULT_LOOK_TIME = 60;
    public static final String RESOURCE = "dialogue.faunaandorchestra.faust";
    private final GreetedPlayers greetedPlayers = new GreetedPlayers();
    private List<Player> playersListening = new ArrayList<>();
    private int nearbyPlayersSearchDelay = 0;

    protected Orion orion;
    protected BlockPos tipCasePos;
    private int lookTime;
    protected int confidence;

    private final AnimationController<Faust> faustController = new AnimationController<>(this, "faust_controller", 5, this::faustState);
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    public Faust(EntityType<? extends AgeableMob> entityType, Level level) {
        super(entityType, level);

        this.setCustomName(Component.translatable("entity.faunaandorchestra.faust"));
        this.tipCasePos = null;
        this.lookTime = DEFAULT_LOOK_TIME;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new RingtailsRunAwayGoal(this, 2.0));
        this.goalSelector.addGoal(1, new FaustFindOrionGoal(this));
    }

    private <E extends GeoAnimatable> PlayState faustState(AnimationState<E> state) {
        if (state.isMoving()) {
            state.getController().setAnimation(WALK);
        } else if (isPlaying()){
            state.getController().setAnimation(PLAYING);
        } else {
            state.getController().setAnimation(IDLE);
        }
        return PlayState.CONTINUE;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (level().isClientSide()) return InteractionResult.SUCCESS;

        ServerPlayer serverPlayer = (ServerPlayer) player;
        if (DialogueManager.isTalking(serverPlayer, this)) return InteractionResult.FAIL;

        this.confidence = ModSavedData.getConfidence((ServerLevel) level(), this, player.getUUID());
        if (this.confidence >= COOL_CONFIDENCE) {
            ModAdvancements.BEFRIEND_FAUST.get().trigger(serverPlayer);
        }
        // The dialogue uses the confidence from before this visit
        talkTo(serverPlayer);
        ModSavedData.saveConfidence((ServerLevel) level(), this, player.getUUID(), this.confidence + 1);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);

        BlockPos pos = new BlockPos(compound.getInt("X"), compound.getInt("Y"), compound.getInt("Z"));
        if (!(pos.getX() == 0 && pos.getY() == 0 && pos.getZ() == 0)) {
            this.tipCasePos = pos;
        }

    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        if (tipCasePos != null) {
            compound.putInt("X", tipCasePos.getX());
            compound.putInt("Y", tipCasePos.getY());
            compound.putInt("Z", tipCasePos.getZ());
        }

    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Override
    protected void tickDeath() {
        if (orion != null) {
            orion.setFaust(null);
        }
        super.tickDeath();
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
                    ModAdvancements.MEET_RINGTAILS.get().trigger((ServerPlayer) player);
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

        if (tipCasePos != null && orion != null) {
            if (lookTime > 0) {
                lookTime--;
            } else {
                Vec3 vec3 = new Vec3(tipCasePos.getX(), tipCasePos.getY(), tipCasePos.getZ());
                this.lookAt(EntityAnchorArgument.Anchor.FEET, vec3);
                orion.lookAt(EntityAnchorArgument.Anchor.FEET, vec3);
                lookTime = DEFAULT_LOOK_TIME;
            }
        }

        super.tick();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(faustController);
    }

    public void setOrion(Orion orion) {
        this.orion = orion;
    }

    public Orion getOrion() {
        return orion;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    public ResourceLocation getIcon() {
        return ICON;
    }

    @Override
    public Conversation chooseDialogue(ServerPlayer player) {
        // " #" at the end is an animated laugh
        boolean goodMorning = greetedPlayers.greet(player);
        if (confidence == -1) {
            return Conversation.of(Component.translatable(RESOURCE + "2", player.getDisplayName()));
        } else if (confidence == 0 && goodMorning) {
            return Conversation.of(Component.translatable(RESOURCE + "0"));
        } else if (confidence > 0 && confidence <= COOL_CONFIDENCE && goodMorning) {
            return Conversation.of(Component.translatable(RESOURCE + "1", player.getDisplayName()));
        } else if (confidence > COOL_CONFIDENCE && goodMorning) {
            return Conversation.of(Component.translatable(RESOURCE + "1s"));
        }

        int randomDialogue = random.nextInt(3, 20);
        if (randomDialogue >= 16 && confidence > COOL_CONFIDENCE) return Conversation.of(Component.translatable(RESOURCE + randomDialogue + "s"));
        return Conversation.of(Component.translatable(RESOURCE + randomDialogue));
    }

    /** Thanks for reaching a tip reward (1, 2 or 3). Orion, Faust or both talk. */
    public static DialogueLine prizeDialogue(int prize) {
        int x = 107 - 5;
        int y = 136;
        List<DialogueIcon> icons = switch (prize) {
            case 2 -> List.of(new DialogueIcon(ICON, x, y, 49, 60));
            case 3 -> List.of(new DialogueIcon(Orion.ICON, x, y, 49, 60), new DialogueIcon(ICON, x + 15, y, 49, 60));
            default -> List.of(new DialogueIcon(Orion.ICON, x, y, 49, 60));
        };
        return new DialogueLine(
                Component.translatable("dialogue.faunaandorchestra.ringtails_prize" + prize),
                icons,
                prize == 3 ? 10 : 0,
                DialogueLine.THREE_LINES_SHIFT,
                DialogueLine.DEFAULT_TEXT_WIDTH
        );
    }

    public BlockPos getTipCasePos() {
        return tipCasePos;
    }

    public void setTipCasePos(BlockPos pos) {
        this.tipCasePos = pos;
    }
}
