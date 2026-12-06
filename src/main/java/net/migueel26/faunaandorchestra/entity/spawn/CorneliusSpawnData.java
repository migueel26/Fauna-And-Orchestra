package net.migueel26.faunaandorchestra.entity.spawn;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Resembles the Wandering Trader's spawn data and logic
 */
public class CorneliusSpawnData extends SavedData {
    // Ticks left until the band can appear, it stays at 0 until they spawn
    private int spawnDelay = CorneliusBandSpawner.SPAWN_DELAY;
    // Failed rolls (nights slept, or days if sleeping is disabled) since the counter reached 0
    private int armedNights = 0;

    public static CorneliusSpawnData load(CompoundTag tag, HolderLookup.Provider registries) {
        CorneliusSpawnData data = new CorneliusSpawnData();
        if (tag.contains("SpawnDelay")) {
            data.spawnDelay = tag.getInt("SpawnDelay");
        }
        data.armedNights = tag.getInt("ArmedNights");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("SpawnDelay", spawnDelay);
        tag.putInt("ArmedNights", armedNights);
        return tag;
    }

    // Always stored in the overworld so it is shared by every dimension
    public static CorneliusSpawnData from(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(new Factory<>(CorneliusSpawnData::new, CorneliusSpawnData::load), "cornelius_band_spawner");
    }

    public int getSpawnDelay() {
        return spawnDelay;
    }

    public void setSpawnDelay(int spawnDelay) {
        this.spawnDelay = spawnDelay;
        setDirty();
    }

    public int getArmedNights() {
        return armedNights;
    }

    public void setArmedNights(int armedNights) {
        this.armedNights = armedNights;
        setDirty();
    }
}
