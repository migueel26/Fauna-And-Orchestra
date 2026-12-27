package net.migueel26.faunaandorchestra.mixins.client;

import net.migueel26.faunaandorchestra.mixins.client.accessors.StructurePieceAccessor;
import net.migueel26.faunaandorchestra.util.StructureUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.IglooPieces;
import net.minecraft.world.level.levelgen.structure.structures.IglooStructure;
import net.minecraft.world.level.levelgen.structure.structures.JungleTemplePiece;
import net.minecraft.world.level.levelgen.structure.structures.JungleTempleStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Structure.class)
public class MixinStructure {
    @Inject(method = "afterPlace", at = @At("RETURN"))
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
        if ((Object) this instanceof JungleTempleStructure jungleTempleStructure) {
            for (StructurePiece piece : pieces.pieces()) {
                if (piece instanceof JungleTemplePiece templePiece) {

                    StructurePieceAccessor access = (StructurePieceAccessor) piece;
                    int wx = access.invokeGetWorldX(8, 7);
                    int wy = access.invokeGetWorldY(1);
                    int wz = access.invokeGetWorldZ(7, 8);
                    BlockPos pos = new BlockPos(wx, wy, wz);

                    //level.setBlock(pos, ModBlocks.DAM_BLOCK.get().defaultBlockState(), 3);

                    StructureUtil.spawnWanderingKoala(level, boundingBox, pos);

                    return;
                }
            }
        } else if ((Object) this instanceof IglooStructure iglooStructure) {
            // The top piece is always added last
            for (StructurePiece piece : pieces.pieces().reversed()) {
                if (piece instanceof IglooPieces.IglooPiece iglooPiece) {

                    // Place inside the igloo
                    BlockPos offset = StructureTemplate.calculateRelativePosition(iglooPiece.placeSettings(), new BlockPos(3, 0, 2));
                    // The template position keeps a placeholder height, the bounding box has the real one
                    BlockPos pos = iglooPiece.templatePosition().offset(offset).atY(iglooPiece.getBoundingBox().minY() + 1);

                    //level.setBlock(pos, ModBlocks.DAM_BLOCK.get().defaultBlockvState(), 3);

                    StructureUtil.spawnWanderingKoala(level, boundingBox, pos);

                    return;
                }
            }
        }
    }
}
