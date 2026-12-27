package net.migueel26.faunaandorchestra.util;

import net.migueel26.faunaandorchestra.entity.ModEntities;
import net.migueel26.faunaandorchestra.entity.custom.WanderingKoalaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.event.EventHooks;

public class StructureUtil {
    public static void spawnWanderingKoala(WorldGenLevel level, BoundingBox chunkBox, BlockPos pos) {
        if (chunkBox.isInside(pos)) {
            WanderingKoalaEntity koala = ModEntities.WANDERING_KOALA.get().create(level.getLevel());

            if (koala == null) return;

            float yRot = Mth.wrapDegrees(level.getRandom().nextFloat() * 360.0F);
            koala.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yRot, 0.0F);
            koala.yHeadRot = yRot;
            koala.yBodyRot = yRot;
            EventHooks.finalizeMobSpawn(koala, level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
            level.addFreshEntityWithPassengers(koala);
        }
    }
}
