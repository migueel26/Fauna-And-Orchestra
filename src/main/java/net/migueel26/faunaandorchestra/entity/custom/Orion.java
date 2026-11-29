package net.migueel26.faunaandorchestra.entity.custom;

import net.migueel26.faunaandorchestra.dialogue.Conversation;
import net.migueel26.faunaandorchestra.FaunaAndOrchestra;
import net.migueel26.faunaandorchestra.advancements.ModAdvancements;
import net.migueel26.faunaandorchestra.dialogue.DialogueManager;
import net.migueel26.faunaandorchestra.dialogue.GreetedPlayers;
import net.migueel26.faunaandorchestra.entity.goals.RingtailsRunAwayGoal;
import net.migueel26.faunaandorchestra.util.ModSavedData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

public class Orion extends TravellingMusician implements GeoEntity {
    private static final RawAnimation PLAYING = RawAnimation.begin().thenPlay("playing");
    private static final RawAnimation WALK = RawAnimation.begin().thenPlay("walk");
    private static final RawAnimation IDLE = RawAnimation.begin().thenPlay("idle");
    public static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(FaunaAndOrchestra.MOD_ID, "textures/gui/entity/orion_icon.png");
    public static final int COOL_CONFIDENCE = 35;
    public static final String RESOURCE = "dialogue.faunaandorchestra.orion";
    private final GreetedPlayers greetedPlayers = new GreetedPlayers();
    protected Faust faust;
    private final AnimationController<Orion> orionController = new AnimationController<>(this, "orion_controller", 5, this::orionState);
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    int confidence;
    public Orion(EntityType<? extends AgeableMob> entityType, Level level) {
        super(entityType, level);

        this.setCustomName(Component.translatable("entity.faunaandorchestra.orion"));
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new RingtailsRunAwayGoal(this, 2.0));
    }

    private <E extends GeoAnimatable> PlayState orionState(AnimationState<E> state) {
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
            ModAdvancements.BEFRIEND_ORION.get().trigger(serverPlayer);
        }
        // The dialogue uses the confidence from before this visit
        talkTo(serverPlayer);
        ModSavedData.saveConfidence((ServerLevel) level(), this, player.getUUID(), this.confidence + 1);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(orionController);
    }

    public void setFaust(Faust faust) {
        this.faust = faust;
    }

    public Faust getFaust() {
        return faust;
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
            return Conversation.of(Component.translatable(RESOURCE + "1"));
        } else if (confidence > COOL_CONFIDENCE && goodMorning) {
            return Conversation.of(Component.translatable(RESOURCE + "1s", player.getDisplayName()));
        }

        int randomDialogue = random.nextInt(3, 20);
        if (randomDialogue >= 16 && confidence > COOL_CONFIDENCE) return Conversation.of(Component.translatable(RESOURCE + randomDialogue + "s"));
        return Conversation.of(Component.translatable(RESOURCE + randomDialogue));
    }
}
