package net.migueel26.faunaandorchestra.event;

import net.migueel26.faunaandorchestra.Config;
import net.migueel26.faunaandorchestra.FaunaAndOrchestra;
import net.migueel26.faunaandorchestra.block.ModBlocks;
import net.migueel26.faunaandorchestra.block.custom.TipCaseBlock;
import net.migueel26.faunaandorchestra.block.entity.TipCaseBlockEntity;
import net.migueel26.faunaandorchestra.component.ModDataComponents;
import net.migueel26.faunaandorchestra.dialogue.DialogueManager;
import net.migueel26.faunaandorchestra.effect.ModEffects;
import net.migueel26.faunaandorchestra.entity.ModEntities;
import net.migueel26.faunaandorchestra.entity.custom.*;
import net.migueel26.faunaandorchestra.entity.spawn.CorneliusBandSpawner;
import net.migueel26.faunaandorchestra.entity.spawn.CrowRaidSpawner;
import net.migueel26.faunaandorchestra.item.ModItems;
import net.migueel26.faunaandorchestra.item.custom.RingtailsPosterItem;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.RegisterStructureConversionsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import vazkii.patchouli.api.PatchouliAPI;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

@EventBusSubscriber(modid = FaunaAndOrchestra.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class ModGameEvents {
    private static final AtomicInteger MUSICALITY_INDEX = new AtomicInteger();
    public static final float BUG_CHANCE = 0.1f;

    // DIALOGUES
    @SubscribeEvent
    public static void tickDialogues(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            DialogueManager.tick(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void removeDialogueOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            DialogueManager.remove(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void clearDialoguesOnServerStop(ServerStoppedEvent event) {
        DialogueManager.clear();
        CorneliusBandSpawner.clear();
        CrowRaidSpawner.clear();
    }

    // CORNELIUS BAND
    @SubscribeEvent
    public static void onPlayerWakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer && !event.wakeImmediately() && !event.updateLevel()) {
            CorneliusBandSpawner.onPlayerWokeUp(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void tickCorneliusBandSpawner(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            CorneliusBandSpawner.tick(serverLevel);
        }
    }

    // CROW RAIDS
    @SubscribeEvent
    public static void tickCrowRaidSpawner(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            CrowRaidSpawner.tick(serverLevel);
        }
    }

    @SubscribeEvent
    public static void quirkyFrogChoir(EntityTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide() &&
                event.getEntity().tickCount % 60 == 0 &&
                event.getEntity().level().getRandom().nextFloat() <= 0.01F &&
                event.getEntity() instanceof QuirkyFrogEntity quirkyFrog
                && quirkyFrog.isAptForChoir()) {

            List<QuirkyFrogEntity> nearbyFrogs = quirkyFrog.level().getEntitiesOfClass(QuirkyFrogEntity.class, quirkyFrog.getBoundingBox().inflate(30))
                    .stream().filter(QuirkyFrogEntity::isAptForChoir).toList();

            if (nearbyFrogs.size() >= 5) {
                List<QuirkyFrogEntity> frogChoir = nearbyFrogs.stream().limit(5).toList();
                QuirkyFrogEntity choirConductor = frogChoir.getFirst();
                choirConductor.setFrogChoir(frogChoir.subList(1, frogChoir.size()));
                for (QuirkyFrogEntity chorister : choirConductor.getFrogChoir()) {
                    chorister.setSinging(true);
                    chorister.setReady(false);
                }
            }
        }
    }

    @SubscribeEvent
    public static void whistleClickOnEntity(PlayerInteractEvent.EntityInteractSpecific event) {
        ItemStack stack = event.getItemStack();

        if (stack.is(ModItems.WHISTLE) && event.getTarget() instanceof TamableAnimal animal) {
            stack.use(event.getLevel(), event.getEntity(), event.getHand());
        }
    }

    @SubscribeEvent
    public static void assignMusicality(FinalizeSpawnEvent event) {
        // Wild Emperor Penguins can't be tamed, so they would waste the turn of their babies
        if (event.getEntity() instanceof MusicalEntity musicalEntity && !musicalEntity.isBaby()
                && !(musicalEntity instanceof EmperorPenguinEntity)) {
            // One in every three is musical
            if (MUSICALITY_INDEX.getAndUpdate(i -> (i + 1) % 3) == 2) {
                musicalEntity.setMusical(true);
            }
        }
    }

    @SubscribeEvent
    public static void placeTipCase(BlockEvent.EntityPlaceEvent event) {
        Entity entity = event.getEntity();
        BlockState block = event.getPlacedBlock();
        if (block.getBlock() == ModBlocks.TIP_CASE.get() && entity instanceof Player player
                && !player.getMainHandItem().is(ModItems.ICON.get()) && !player.getOffhandItem().is(ModItems.ICON.get())) {
            ((TipCaseBlockEntity) event.getLevel().getBlockEntity(event.getPos())).setOwner(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onBoogieEnd(MobEffectEvent.Expired event) {
        if (event.getEffectInstance().is(ModEffects.BOOGIE)) {
            if (event.getEntity() instanceof PathfinderMob mob) {
                mob.setNoAi(false);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        CompoundTag persistentData = player.getPersistentData();
        CompoundTag data = persistentData.getCompound(ServerPlayer.PERSISTED_NBT_TAG);

        if (!data.getBoolean("hasJoinedBefore")) {
            data.putBoolean("hasJoinedBefore", true);
            persistentData.put(ServerPlayer.PERSISTED_NBT_TAG, data);

            if (Config.anyaSpawn) {
                // Anya SHOULD spawn
                Vec3 look = player.getLookAngle(); // The player's look direction (normalized)
                double distance = 2.0;

                AnyaGhost anyaGhost = new AnyaGhost(ModEntities.ANYA_GHOST.get(), event.getEntity().level());
                anyaGhost.setPos(player.position().add(
                        look.x * distance,
                        look.y * distance,   // Slightly above ground if needed
                        look.z * distance
                ));

                anyaGhost.lookAt(EntityAnchorArgument.Anchor.FEET, player.position().add(0, 1, 0));
                anyaGhost.lookAt(EntityAnchorArgument.Anchor.EYES, player.position().add(0, 1, 0));
                anyaGhost.setYRot(anyaGhost.getYHeadRot());
                anyaGhost.setYBodyRot(anyaGhost.getYRot());
                anyaGhost.setPlayerUUID(player.getUUID());

                player.level().addFreshEntity(anyaGhost);
            } else {
                // Anya SHOULD NOT spawn
                if (Config.giveBook) {
                    // The book SHOULD BE given
                    player.addItem(PatchouliAPI.get().getBookStack(ResourceLocation.fromNamespaceAndPath(FaunaAndOrchestra.MOD_ID, "symphonia")));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onFaustTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Faust faust && faust.getTipCasePos() == null && faust.getOrion() != null) {
            Vec3 vec = faust.position().subtract(faust.getOrion().position());
            Direction facing = Direction.getNearest(vec);
            Direction direction = Direction.getNearest(vec.yRot((float) (Math.PI/2)));

            BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos(faust.getX(), faust.getY(), faust.getZ());
            blockPos = blockPos.move(direction);
            event.getEntity().level().setBlock(blockPos,
                    ModBlocks.TIP_CASE.get().defaultBlockState().setValue(TipCaseBlock.FACING, facing), 3);
            ((TipCaseBlockEntity) event.getEntity().level().getBlockEntity(blockPos)).setOwner(faust.getUUID());

            faust.setTipCasePos(blockPos);

            BlockPos headPos = blockPos.move(facing.getOpposite());
            event.getEntity().level().setBlock(headPos,
                    ModBlocks.TIP_CASE.get().defaultBlockState().setValue(TipCaseBlock.FACING, facing).setValue(TipCaseBlock.PART, BedPart.HEAD), 3);
            ((TipCaseBlockEntity) event.getEntity().level().getBlockEntity(headPos)).setOwner(faust.getUUID());
        }
    }

    @SubscribeEvent
    public static void onToolModification(BlockEvent.BlockToolModificationEvent event) {
        if (event.isSimulated()) return;

        if (event.getLevel() instanceof ServerLevel level) {
            BlockState originalState = event.getState();
            RandomSource random = level.getRandom();
            float chance = random.nextFloat();

            if (chance <= BUG_CHANCE) {
                ItemStack bug = ItemStack.EMPTY;
                BlockPos pos = event.getPos();
                int quantity = random.nextIntBetweenInclusive(1, 3);

                if (originalState.getToolModifiedState(event.getContext(), ItemAbilities.SHOVEL_FLATTEN, true) != null) {
                    bug = new ItemStack(ModItems.WORM.get(), quantity);
                } else if (originalState.is(BlockTags.LOGS) && !originalState.is(Tags.Blocks.STRIPPED_LOGS)) {
                    bug = new ItemStack(ModItems.INSECT.get(), quantity);
                }

                if (!bug.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY() + 1, pos.getZ(), bug);
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, event.getState()),
                            pos.getCenter().x, pos.getY()+1, pos.getCenter().z, 15, 0.15, 0.05, 0.15, 0.05);
                }
            }
        }
    }

    @SubscribeEvent
    public static void registerTooltips(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();

        if (stack.has(ModDataComponents.SENDER)) {
            event.getToolTip().add(
                    Component.translatable("tooltip.faunaandorchestra.sender").append(stack.get(ModDataComponents.SENDER))
                            .withStyle(ChatFormatting.GRAY));
        }

        if (stack.has(ModDataComponents.RECEIVER)) {
            event.getToolTip().add(
                    Component.translatable("tooltip.faunaandorchestra.receiver").append(stack.get(ModDataComponents.RECEIVER))
                            .withStyle(ChatFormatting.GRAY));
        }

        if (stack.has(ModDataComponents.POSITION)) {
            BlockPos pos = stack.get(ModDataComponents.POSITION);
            event.getToolTip().add(
                    Component.translatable("tooltip.faunaandorchestra.mailbox").append(pos.getX() + " " + pos.getY() + " " + pos.getZ())
                            .withStyle(ChatFormatting.GRAY)
            );
        }
    }
}
