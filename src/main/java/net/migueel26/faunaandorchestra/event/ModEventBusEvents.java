package net.migueel26.faunaandorchestra.event;

import net.migueel26.faunaandorchestra.FaunaAndOrchestra;
import net.migueel26.faunaandorchestra.client.entity.TermiteBabyRenderer;
import net.migueel26.faunaandorchestra.effect.ModEffects;
import net.migueel26.faunaandorchestra.entity.ModEntities;
import net.migueel26.faunaandorchestra.entity.custom.*;
import net.migueel26.faunaandorchestra.entity.custom.boss.ComposerCanonEntity;
import net.migueel26.faunaandorchestra.entity.custom.boss.TheGreatComposer;
import net.migueel26.faunaandorchestra.entity.custom.jazzy_dammys.DanB;
import net.migueel26.faunaandorchestra.entity.custom.jazzy_dammys.Delroy;
import net.migueel26.faunaandorchestra.entity.custom.jazzy_dammys.Denise;
import net.migueel26.faunaandorchestra.entity.custom.jazzy_dammys.Denzel;
import net.migueel26.faunaandorchestra.entity.custom.koala_workers.AbstractKoalaWorker;
import net.migueel26.faunaandorchestra.entity.custom.koala_workers.FarmerKoalaEntity;
import net.migueel26.faunaandorchestra.entity.custom.koala_workers.TailorKoalaEntity;
import net.migueel26.faunaandorchestra.entity.custom.koala_workers.WorkerKoalaEntity;
import net.migueel26.faunaandorchestra.entity.custom.village_trotters.Cornelius;
import net.migueel26.faunaandorchestra.entity.custom.village_trotters.VillageTrotterEntity;
import net.migueel26.faunaandorchestra.item.ModCreativeModeTabs;
import net.migueel26.faunaandorchestra.networking.*;
import net.migueel26.faunaandorchestra.effect.potion.ModPotions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = FaunaAndOrchestra.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public class ModEventBusEvents {
    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.MANTIS.get(), MantisEntity.createAttributes().build());
        event.put(ModEntities.QUIRKY_FROG.get(), QuirkyFrogEntity.createAttributes().build());
        event.put(ModEntities.PENGUIN.get(), PenguinEntity.createAttributes().build());
        event.put(ModEntities.EMPEROR_PENGUIN.get(), EmperorPenguinEntity.createAttributes().build());
        event.put(ModEntities.RED_PANDA.get(), RedPandaEntity.createAttributes().build());
        event.put(ModEntities.MACAW.get(), MacawEntity.createAttributes().build());
        event.put(ModEntities.BEAVER.get(), BeaverEntity.createAttributes().build());
        event.put(ModEntities.LEMUR.get(), LemurEntity.createAttributes().build());
        event.put(ModEntities.MADAME_BUTTERFLY.get(), MadameButterflyEntity.createAttributes().build());
        event.put(ModEntities.SEA_LION.get(), SeaLionEntity.createAttributes().build());

        event.put(ModEntities.WANDERING_KOALA.get(), WanderingKoalaEntity.createAttributes().build());
        event.put(ModEntities.BUTLER_KOALA.get(), ButlerKoalaEntity.createAttributes().build());
        event.put(ModEntities.WORKER_KOALA.get(), WorkerKoalaEntity.createAttributes().build());
        event.put(ModEntities.MELOMANCER_KOALA.get(), AbstractKoalaWorker.createAttributes().build());
        event.put(ModEntities.TAILOR_KOALA.get(), TailorKoalaEntity.createAttributes().build());
        event.put(ModEntities.FARMER_KOALA.get(), FarmerKoalaEntity.createAttributes().build());

        event.put(ModEntities.FAUST.get(), Faust.createMusicianAttributes().build());
        event.put(ModEntities.ORION.get(), Orion.createMusicianAttributes().build());
        event.put(ModEntities.ANYA_GHOST.get(), AnyaGhost.createAttributes().build());
        event.put(ModEntities.WISE_TREE.get(), WiseTree.createAttributes().build());
        event.put(ModEntities.DAN_B.get(), DanB.createMusicianAttributes().build());
        event.put(ModEntities.DELROY.get(), Delroy.createMusicianAttributes().build());
        event.put(ModEntities.DENISE.get(), Denise.createMusicianAttributes().build());
        event.put(ModEntities.DENZEL.get(), Denzel.createMusicianAttributes().build());
        event.put(ModEntities.CORNELIUS.get(), Cornelius.createMusicianAttributes().build());
        event.put(ModEntities.VILLAGE_TROTTER.get(), VillageTrotterEntity.createMusicianAttributes().build());
        event.put(ModEntities.TERMITE_QUEEN.get(), TermiteQueen.createTermiteQueenAttributes().build());
        event.put(ModEntities.TERMITE_BABY.get(), TermiteBaby.createTermiteBabyAttributes().build());

        event.put(ModEntities.SINGING_SPROUTLING.get(), SproutlingEntity.createAttributes().build());
        event.put(ModEntities.LIVING_MUSIC.get(), LivingMusicEntity.createAttributes().build());
        event.put(ModEntities.BUTTERFLY.get(), ButterflyEntity.createAttributes().build());
        event.put(ModEntities.TERMITE.get(), TermiteEntity.createAttributes().build());
        event.put(ModEntities.CROW.get(), CrowEntity.createAttributes().build());

        event.put(ModEntities.WANDERING_NOTE.get(), ButterflyEntity.createAttributes().build());
        event.put(ModEntities.THE_GREAT_COMPOSER.get(), TheGreatComposer.createAttributes().build());
        event.put(ModEntities.THE_GREAT_COMPOSER_CANON.get(), ComposerCanonEntity.createAttributes().build());
        event.put(ModEntities.PLAYER_CANON.get(), PlayerCanonEntity.createAttributes().build());
    }

    @SubscribeEvent
    public static void addPotionsToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTab().equals(ModCreativeModeTabs.FAUNA_AND_ORCHESTRA.get())) {
            event.accept(PotionContents.createItemStack(Items.POTION, ModPotions.ABSOLUTE_HEARING_POTION), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }

    @SubscribeEvent
    public static void onAttributeModifiers(EntityAttributeModificationEvent event) {
        ModEffects.OVERWHELMING_SLOWNESS.value().addAttributeModifier(
                Attributes.MOVEMENT_SPEED,
                ResourceLocation.fromNamespaceAndPath(FaunaAndOrchestra.MOD_ID, "overwhelming_slowness"),
                -0.90D,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        );
    }

    @SubscribeEvent
    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(ModEntities.MANTIS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                MantisEntity::checkMantisSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.PENGUIN.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Goat::checkGoatSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.EMPEROR_PENGUIN.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Goat::checkGoatSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.RED_PANDA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.MACAW.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING,
                MacawEntity::checkMacawSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.QUIRKY_FROG.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                QuirkyFrogEntity::checkFrogSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.BEAVER.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BeaverEntity::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.LEMUR.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                LemurEntity::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.BUTTERFLY.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ButterflyEntity::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.SEA_LION.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SeaLionEntity::checkSeaLionSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        // MOTION_BLOCKING so crows can spawn over the leaves of dark forests
        event.register(ModEntities.CROW.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING,
                CrowEntity::checkCrowSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(
                RestartOrchestraMusicC2SPayload.TYPE,
                RestartOrchestraMusicC2SPayload.STREAM_CODEC,
                (payload, context) -> ServerPayloadHandler.handleRestartOrchestraOnNetwork(payload, context)
        );
        registrar.playToServer(
                TailorKoalaStartSewingC2SPayload.TYPE,
                TailorKoalaStartSewingC2SPayload.STREAM_CODEC,
                (payload, context) -> ServerPayloadHandler.handleTailorKoalaStartSewingOnNetwork(payload, context)
        );
        registrar.playToServer(
                WriteMailC2SPayload.TYPE,
                WriteMailC2SPayload.STREAM_CODEC,
                (payload, context) -> ServerPayloadHandler.handleWriteEmailOnNetwork(payload, context)
        );
        registrar.playToServer(
                EraseMailC2SPayload.TYPE,
                EraseMailC2SPayload.STREAM_CODEC,
                (payload, context) -> ServerPayloadHandler.handleEraseEmailOnNetwork(payload, context)
        );
        registrar.playToServer(
                MailbirdFlyAwayC2SPayload.TYPE,
                MailbirdFlyAwayC2SPayload.STREAM_CODEC,
                (payload, context) -> ServerPayloadHandler.handleMailbirdFlyAwayOnNetwork(payload, context)
        );
        registrar.playToServer(
                AdvanceDialogueC2SPayload.TYPE,
                AdvanceDialogueC2SPayload.STREAM_CODEC,
                (payload, context) -> ServerPayloadHandler.handleAdvanceDialogueOnNetwork(payload, context)
        );
        registrar.playToServer(
                RateCorneliusSongC2SPayload.TYPE,
                RateCorneliusSongC2SPayload.STREAM_CODEC,
                (payload, context) -> ServerPayloadHandler.handleRateCorneliusSongOnNetwork(payload, context)
        );
        registrar.playToClient(
                StartOrchestraMusicS2CPayload.TYPE,
                StartOrchestraMusicS2CPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleStartOrchestraOnNetwork(payload, context)
        );
        registrar.playToClient(
                RestartOrchestraMusicS2CPayload.TYPE,
                RestartOrchestraMusicS2CPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleRestartOrchestraOnNetwork(payload, context)
        );
        registrar.playToClient(
                StopMusicS2CPayload.TYPE,
                StopMusicS2CPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleStopMusicOnNetwork(payload, context)
        );
        registrar.playToClient(
                StartAmbientMusicS2CPayload.TYPE,
                StartAmbientMusicS2CPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleStartAmbientMusicOnNetwork(payload, context)
        );
        registrar.playToClient(
                StopOrchestraMusicS2CPayload.TYPE,
                StopOrchestraMusicS2CPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleStopOrchestraOnNetwork(payload, context)
        );
        registrar.playToClient(
                ShowTitlePlayerS2CPayload.TYPE,
                ShowTitlePlayerS2CPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleShowTitleOnNetwork(payload, context)
        );
        registrar.playToClient(
                SyncOwnableBEPayloadS2C.TYPE,
                SyncOwnableBEPayloadS2C.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleSyncOwnableBEOnNetwork(payload, context)
        );
        registrar.playToClient(
                StartPlayerInstrumentMusicS2CPayload.TYPE,
                StartPlayerInstrumentMusicS2CPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleStartPlayerInstrumentMusicS2COnNetwork(payload, context)
        );
        registrar.playToClient(
                StartDialogueS2CPayload.TYPE,
                StartDialogueS2CPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleStartDialogueOnNetwork(payload, context)
        );
        registrar.playToClient(
                EndDialogueS2CPayload.TYPE,
                EndDialogueS2CPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleEndDialogueOnNetwork(payload, context)
        );
    }


}
