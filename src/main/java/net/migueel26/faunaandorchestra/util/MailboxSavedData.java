package net.migueel26.faunaandorchestra.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/** Position of every mailbox (lower half) in a dimension, so mail can find its address without reading any block. */
public class MailboxSavedData extends SavedData {
    private static final String POSITIONS_KEY = "Mailboxes";
    // How far from the written address a mailbox can be
    private static final int ADDRESS_MARGIN = 6;
    private final Set<BlockPos> positions = new HashSet<>();

    public static MailboxSavedData load(CompoundTag tag, HolderLookup.Provider lookupProvider) {
        MailboxSavedData data = new MailboxSavedData();
        for (long pos : tag.getLongArray(POSITIONS_KEY)) {
            data.positions.add(BlockPos.of(pos));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray(POSITIONS_KEY, positions.stream().map(BlockPos::asLong).toList());
        return tag;
    }

    public static MailboxSavedData from(ServerLevel level) {
        return level.getDataStorage()
                .computeIfAbsent(new Factory<>(MailboxSavedData::new, MailboxSavedData::load), "faunaandorchestra_mailboxes");
    }

    public void add(BlockPos pos) {
        if (positions.add(pos.immutable())) {
            setDirty();
        }
    }

    public void remove(BlockPos pos) {
        if (positions.remove(pos)) {
            setDirty();
        }
    }

    @Nullable
    public BlockPos findClosest(BlockPos address) {
        BlockPos closest = null;
        for (BlockPos pos : positions) {
            if (isWithinMargin(pos, address) && (closest == null || pos.distManhattan(address) < closest.distManhattan(address))) {
                closest = pos;
            }
        }
        return closest;
    }

    private static boolean isWithinMargin(BlockPos pos, BlockPos address) {
        int dy = pos.getY() - address.getY();
        // The upper half also counts, so the lower one can be a block further down
        return Math.abs(pos.getX() - address.getX()) <= ADDRESS_MARGIN
                && Math.abs(pos.getZ() - address.getZ()) <= ADDRESS_MARGIN
                && dy >= -ADDRESS_MARGIN - 1 && dy <= ADDRESS_MARGIN;
    }
}
