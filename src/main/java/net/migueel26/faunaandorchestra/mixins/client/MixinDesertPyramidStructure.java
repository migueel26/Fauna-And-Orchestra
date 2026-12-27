package net.migueel26.faunaandorchestra.mixins.client;

import net.migueel26.faunaandorchestra.mixins.client.accessors.StructurePieceAccessor;
import net.migueel26.faunaandorchestra.util.StructureUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.DesertPyramidPiece;
import net.minecraft.world.level.levelgen.structure.structures.DesertPyramidStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DesertPyramidStructure.class)
public abstract class MixinDesertPyramidStructure {
    @Inject(
            method = "afterPlace",
            at = @At("TAIL")
    )
    private void spawnEntityInPyramid(
            WorldGenLevel level,
            StructureManager structureManager,
            ChunkGenerator chunkGenerator,
            RandomSource random,
            BoundingBox boundingBox,
            ChunkPos chunkPos,
            PiecesContainer pieces,
            CallbackInfo ci
    ) {
        for (StructurePiece piece : pieces.pieces()) {
            if (piece instanceof DesertPyramidPiece pyramidPiece) {

                StructurePieceAccessor access = (StructurePieceAccessor) piece;
                int wx = access.invokeGetWorldX(10, 10);
                int wy = access.invokeGetWorldY(1);
                int wz = access.invokeGetWorldZ(10, 10);
                BlockPos pos = new BlockPos(wx, wy, wz);

                //level.setBlock(pos, ModBlocks.DAM_BLOCK.get().defaultBlockState(), 3);

                StructureUtil.spawnWanderingKoala(level, boundingBox, pos);

                return;
            }
        }
    }
}
