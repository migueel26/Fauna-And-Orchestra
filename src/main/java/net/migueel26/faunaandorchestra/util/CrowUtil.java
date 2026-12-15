package net.migueel26.faunaandorchestra.util;

import net.migueel26.faunaandorchestra.block.ModPoiTypes;
import net.migueel26.faunaandorchestra.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.ArrayList;
import java.util.List;

public class CrowUtil {
    // Scarecrows protect the crops this close to them
    public static final int SCARECROW_RADIUS = 16;
    private static final int SCARECROW_VERTICAL_RADIUS = 8;

    public static boolean isCotton(ItemStack stack) {
        return stack.is(ModItems.COTTON.get());
    }

    public static boolean carriesCotton(Player player) {
        return player.getInventory().contains(CrowUtil::isCotton);
    }

    public static void dropCotton(Player player) {
        ItemStack dropped = ItemStack.EMPTY;
        if (isCotton(player.getMainHandItem())) {
            dropped = player.getItemInHand(InteractionHand.MAIN_HAND).split(1);
        } else if (isCotton(player.getOffhandItem())) {
            dropped = player.getItemInHand(InteractionHand.OFF_HAND).split(1);
        } else {
            Inventory inventory = player.getInventory();
            List<Integer> slots = new ArrayList<>();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                if (isCotton(inventory.getItem(i))) slots.add(i);
            }
            if (!slots.isEmpty()) {
                dropped = inventory.removeItem(slots.get(player.getRandom().nextInt(slots.size())), 1);
            }
        }
        if (dropped.isEmpty()) return;

        Level level = player.level();
        ItemEntity item = new ItemEntity(level, player.getX(), player.getEyeY() - 0.3, player.getZ(), dropped);
        float angle = player.getRandom().nextFloat() * ((float) Math.PI * 2.0F);
        item.setDeltaMovement(Math.cos(angle) * 0.25, 0.25, Math.sin(angle) * 0.25);
        item.setPickUpDelay(40);
        level.addFreshEntity(item);
    }

    public static boolean isMatureCotton(BlockState state) {
        return state.getBlock() instanceof CropBlock crop && state.is(net.migueel26.faunaandorchestra.block.ModBlocks.COTTON_PLANT.get())
                && crop.isMaxAge(state);
    }

    // Mature cotton crops around pos, using the cotton POI
    public static List<BlockPos> findMatureCotton(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager()
                .getInRange(type -> type.is(ModPoiTypes.MATURE_COTTON.getKey()), pos, radius, PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos)
                .filter(cropPos -> isMatureCotton(level.getBlockState(cropPos)))
                .toList();
    }

    /**
     * TODO: placeholder until the Scarecrow block exists. Then it should be a POI too, like the cotton.
     * For now any block in the #faunaandorchestra:scares_crows tag works as a scarecrow.
     */
    public static boolean isProtectedByScarecrow(Level level, BlockPos pos) {
        int minX = pos.getX() - SCARECROW_RADIUS, maxX = pos.getX() + SCARECROW_RADIUS;
        int minY = Math.max(level.getMinBuildHeight(), pos.getY() - SCARECROW_VERTICAL_RADIUS);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, pos.getY() + SCARECROW_VERTICAL_RADIUS);
        int minZ = pos.getZ() - SCARECROW_RADIUS, maxZ = pos.getZ() + SCARECROW_RADIUS;

        for (int chunkX = SectionPos.blockToSectionCoord(minX); chunkX <= SectionPos.blockToSectionCoord(maxX); chunkX++) {
            for (int chunkZ = SectionPos.blockToSectionCoord(minZ); chunkZ <= SectionPos.blockToSectionCoord(maxZ); chunkZ++) {
                if (!(level.getChunk(chunkX, chunkZ, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false) instanceof LevelChunk chunk)) continue;

                for (int sectionY = SectionPos.blockToSectionCoord(minY); sectionY <= SectionPos.blockToSectionCoord(maxY); sectionY++) {
                    LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(sectionY));
                    if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(ModTags.Blocks.SCARES_CROWS))) continue;

                    int fromX = Math.max(minX, SectionPos.sectionToBlockCoord(chunkX)), toX = Math.min(maxX, SectionPos.sectionToBlockCoord(chunkX) + 15);
                    int fromY = Math.max(minY, SectionPos.sectionToBlockCoord(sectionY)), toY = Math.min(maxY, SectionPos.sectionToBlockCoord(sectionY) + 15);
                    int fromZ = Math.max(minZ, SectionPos.sectionToBlockCoord(chunkZ)), toZ = Math.min(maxZ, SectionPos.sectionToBlockCoord(chunkZ) + 15);
                    for (int x = fromX; x <= toX; x++) {
                        for (int y = fromY; y <= toY; y++) {
                            for (int z = fromZ; z <= toZ; z++) {
                                if (section.getBlockState(x & 15, y & 15, z & 15).is(ModTags.Blocks.SCARES_CROWS)) {
                                    return true;
                                }
                            }
                        }
                    }
                }
            }
        }
        return false;
    }
}
