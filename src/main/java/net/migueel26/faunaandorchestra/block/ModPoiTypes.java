package net.migueel26.faunaandorchestra.block;

import net.migueel26.faunaandorchestra.FaunaAndOrchestra;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;
import java.util.stream.Collectors;

public class ModPoiTypes {
    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, FaunaAndOrchestra.MOD_ID);

    public static final DeferredHolder<PoiType, PoiType> MATURE_COTTON = POI_TYPES.register("mature_cotton",
            () -> new PoiType(matureStates((CropBlock) ModBlocks.COTTON_PLANT.get()), 0, 1));

    private static Set<BlockState> matureStates(CropBlock crop) {
        return crop.getStateDefinition().getPossibleStates().stream()
                .filter(crop::isMaxAge)
                .collect(Collectors.toUnmodifiableSet());
    }

    public static void register(IEventBus eventBus) {
        POI_TYPES.register(eventBus);
    }
}
