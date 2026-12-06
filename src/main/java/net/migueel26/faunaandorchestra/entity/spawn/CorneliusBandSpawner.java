package net.migueel26.faunaandorchestra.entity.spawn;

import net.migueel26.faunaandorchestra.Config;
import net.migueel26.faunaandorchestra.entity.ModEntities;
import net.migueel26.faunaandorchestra.entity.custom.village_trotters.Cornelius;
import net.migueel26.faunaandorchestra.entity.custom.village_trotters.VillageTrotterEntity;
import net.migueel26.faunaandorchestra.entity.custom.village_trotters.VillageTrotterEntity.VillageTrotter;
import net.migueel26.faunaandorchestra.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Something like the Wandering Trader, but instead of spawing randomly, the band only
 * spawns after the player wakes up. As of now the band only spawns after 3 days have passed (ticks)
 * and each night the player sleeps after that has a higher chance of spawning the band.
 * Some modpacks don't let the player sleep, so if the config "cornelius_spawn_after_sleep" is false
 * the roll happens during the day when the counter reaches 0 instead, and a failed roll waits another day.
 */
public class CorneliusBandSpawner {
    // 3 days
    // To not overwhelm the SavedData calls, it only updated every 1200 ticks (1 minute)
    public static final int SPAWN_DELAY = 0;//72000;
    private static final int TICK_INTERVAL = 1200;
    // Without sleeping, how long to wait after a failed roll (1 day)
    private static final int RETRY_DELAY = 24000;

    // Chance on the first night after the counter reaches 0, and how much it grows every night after that
    private static final int BASE_CHANCE = 100;//20;
    private static final int CHANCE_STEP = 20;
    private static final int MAX_CHANCE = 100;

    // No new band if there is already a Cornelius this close to the player
    private static final double EXISTING_BAND_RADIUS = 64.0;

    // Where the band will spawn. Angles relative to the player's view and distances to Cornelius
    private static final float[] ANGLES = {0.0F, 45.0F, -45.0F, 90.0F, -90.0F, 135.0F, -135.0F, 180.0F};
    private static final double[] DISTANCES = {3.0, 4.0, 2.5};
    private static final int[] Y_OFFSETS = {0, 1, -1, 2, -2, 3, -3};

    // Formation, left to right as seen by the player
    private static final VillageTrotter[] FORMATION_TYPES = {
            VillageTrotter.MANTIS, VillageTrotter.MACAW, VillageTrotter.RED_PANDA, VillageTrotter.PENGUIN
    };
    private static final double[] FORMATION_SIDE = {-3.0, -1.5, 1.5, 3.0};
    private static final double[] FORMATION_BEHIND = {1.5, 2.0, 2.0, 1.5};

    // If a musician doesn't fit in its spot, it can move a bit around it (in blocks)
    private static final double SLOT_SEARCH_RADIUS = 1.5;
    private static final double SLOT_SEARCH_STEP = 0.5;
    // But it always stays behind Cornelius
    private static final double MIN_BEHIND = 0.5;
    // {side, behind} offsets around a spot, closest first
    private static final List<double[]> SLOT_OFFSETS = createSlotOffsets();

    private static int tickDelay = TICK_INTERVAL;
    // Players that woke up this tick, they are handled once they are standing up
    // the event is fired before the player is actually standing up, so we need to wait a tick
    // We also keep the bed they slept in (it is still known when the event is fired)
    private static final Map<UUID, BlockPos> wokenPlayers = new LinkedHashMap<>();

    public static void onPlayerWokeUp(ServerPlayer player) {
        if (!Config.corneliusSpawnAfterSleep) return;
        wokenPlayers.putIfAbsent(player.getUUID(), player.getSleepingPos().orElse(null));
    }

    public static void tick(ServerLevel level) {
        if (level.dimension() == Level.OVERWORLD) {
            tickCounter(level);
        }

        if (!wokenPlayers.isEmpty()) {
            handleWokenPlayers(level);
        }
    }

    public static void clear() {
        wokenPlayers.clear();
        tickDelay = TICK_INTERVAL;
    }

    private static void tickCounter(ServerLevel level) {
        // The TICK counter
        tickDelay--;
        if (tickDelay > 0) return;

        // Reset the counter
        tickDelay = TICK_INTERVAL;

        // Decrease the SPAWN DELAY counter by TICK_INTERVAL and save
        CorneliusSpawnData data = CorneliusSpawnData.from(level);
        if (data.getSpawnDelay() > 0) {
            data.setSpawnDelay(Math.max(0, data.getSpawnDelay() - TICK_INTERVAL));
        }

        // Without sleeping, the roll happens here once the counter is at 0
        if (!Config.corneliusSpawnAfterSleep && data.getSpawnDelay() == 0) {
            handleCounterSpawn(level, data);
        }
    }

    private static void handleCounterSpawn(ServerLevel level, CorneliusSpawnData data) {
        // They only show up during the day, the counter stays at 0 until then
        if (!level.isDay()) return;

        List<ServerPlayer> candidates = level.players().stream()
                .filter(CorneliusBandSpawner::canMeetBand)
                .toList();
        // Nobody to meet them, so we keep waiting without spending the roll
        if (candidates.isEmpty()) return;

        if (!roll(level, data)) {
            data.setSpawnDelay(RETRY_DELAY);
            return;
        }

        // If there is no room for the band the counter stays at 0, so they try again in the next interval
        ServerPlayer player = candidates.get(level.getRandom().nextInt(candidates.size()));
        if (trySpawnBand(level, player, null)) {
            data.setSpawnDelay(SPAWN_DELAY);
            data.setArmedNights(0);
        }
    }

    // Returns true if the band should spawn. A failed roll makes the next one more likely
    private static boolean roll(ServerLevel level, CorneliusSpawnData data) {
        int chance = Math.min(BASE_CHANCE + CHANCE_STEP * data.getArmedNights(), MAX_CHANCE);
        if (level.getRandom().nextInt(100) >= chance) {
            data.setArmedNights(data.getArmedNights() + 1);
            return false;
        }
        return true;
    }

    private static void handleWokenPlayers(ServerLevel level) {
        List<ServerPlayer> candidates = new ArrayList<>();
        Map<ServerPlayer, BlockPos> beds = new HashMap<>();

        Iterator<Map.Entry<UUID, BlockPos>> iterator = wokenPlayers.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, BlockPos> entry = iterator.next();
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                iterator.remove();
            } else if (player.level() == level) {
                iterator.remove();
                if (canMeetBand(player)) {
                    candidates.add(player);
                    beds.put(player, entry.getValue());
                }
            }
        }

        if (candidates.isEmpty()) return;

        CorneliusSpawnData data = CorneliusSpawnData.from(level);
        if (data.getSpawnDelay() > 0) return;

        // One roll per night, no matter how many players were sleeping
        if (!roll(level, data)) return;

        // If there is no room for the band the counter stays at 0, so they can come the next night
        ServerPlayer player = candidates.get(level.getRandom().nextInt(candidates.size()));
        if (trySpawnBand(level, player, beds.get(player))) {
            data.setSpawnDelay(SPAWN_DELAY);
            data.setArmedNights(0);
        }
    }

    private static boolean canMeetBand(ServerPlayer player) {
        if (player.isSpectator()) return false;

        // Players who finished the quest never meet them again
        if (player.getPersistentData().getCompound(ServerPlayer.PERSISTED_NBT_TAG).contains("corneliusRating")) {
            return false;
        }

        // We dont want duplicates, thats not canon
        return player.level().getEntitiesOfClass(Cornelius.class,
                player.getBoundingBox().inflate(EXISTING_BAND_RADIUS)).isEmpty();
    }

    private static boolean trySpawnBand(ServerLevel level, ServerPlayer player, @Nullable BlockPos bedPos) {
        Cornelius cornelius = ModEntities.CORNELIUS.get().create(level);
        if (cornelius == null) return false;

        // The type is set first because each one has its own hitbox
        List<VillageTrotterEntity> trotters = new ArrayList<>();
        for (VillageTrotter type : FORMATION_TYPES) {
            VillageTrotterEntity trotter = ModEntities.VILLAGE_TROTTER.get().create(level);
            if (trotter == null) return false;
            trotter.setVillageTrotterType(type);
            trotters.add(trotter);
        }

        // First in front of the bed (past its foot), as if they were waiting for the player to wake up
        BlockState bed = bedPos != null ? level.getBlockState(bedPos) : null;
        if (bed != null && bed.getBlock() instanceof BedBlock) {
            Direction facing = bed.getValue(BedBlock.FACING);
            BlockPos foot = bed.getValue(BedBlock.PART) == BedPart.HEAD ? bedPos.relative(facing.getOpposite()) : bedPos;
            Vec3 origin = Vec3.atBottomCenterOf(foot);
            float yaw = facing.getOpposite().toYRot();

            for (double distance : DISTANCES) {
                if (tryPlaceFormation(level, player, origin, cornelius, trotters, yaw, distance)) {
                    addBand(level, player, cornelius, trotters);
                    return true;
                }
            }
        }

        // Then around the player, who stands up facing the bed
        for (float angle : ANGLES) {
            for (double distance : DISTANCES) {
                if (tryPlaceFormation(level, player, player.position(), cornelius, trotters, player.getYRot() + angle, distance)) {
                    addBand(level, player, cornelius, trotters);
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean tryPlaceFormation(ServerLevel level, Player player, Vec3 origin, Cornelius cornelius,
                                             List<VillageTrotterEntity> trotters, float yaw, double distance) {
        // Forward goes from the origin to Cornelius, right is the right of someone looking that way
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x);

        Vec3 center = origin.add(forward.scale(distance));
        if (!tryPlace(level, cornelius, center, player.getBlockY())) return false;

        // He has to be visible, not behind a wall
        if (!player.hasLineOfSight(cornelius)) return false;

        // Spawned entities are not in the level yet, so we check by hand that they don't overlap
        List<AABB> placed = new ArrayList<>();
        placed.add(cornelius.getBoundingBox());
        double previousSide = Double.NEGATIVE_INFINITY;

        for (int i = 0; i < trotters.size(); i++) {
            VillageTrotterEntity trotter = trotters.get(i);
            double side = tryPlaceInSlot(level, trotter, center, forward, right,
                    FORMATION_SIDE[i], FORMATION_BEHIND[i], previousSide, placed, cornelius.getBlockY());
            if (Double.isNaN(side)) return false;

            previousSide = side;
            placed.add(trotter.getBoundingBox());
        }

        return true;
    }

    // Tries the spot of the formation and then the ones around it. Returns the side used, or NaN if none fits
    private static double tryPlaceInSlot(ServerLevel level, VillageTrotterEntity trotter, Vec3 center, Vec3 forward, Vec3 right,
                                         double slotSide, double slotBehind, double previousSide, List<AABB> placed, int baseY) {
        for (double[] offset : SLOT_OFFSETS) {
            double side = slotSide + offset[0];
            double behind = slotBehind + offset[1];

            // Keep the left to right order and stay behind Cornelius
            if (side <= previousSide || behind < MIN_BEHIND) continue;

            Vec3 pos = center.add(forward.scale(behind)).add(right.scale(side));
            if (tryPlace(level, trotter, pos, baseY) && placed.stream().noneMatch(trotter.getBoundingBox()::intersects)) {
                return side;
            }
        }
        return Double.NaN;
    }

    private static List<double[]> createSlotOffsets() {
        List<double[]> offsets = new ArrayList<>();
        int steps = (int) (SLOT_SEARCH_RADIUS / SLOT_SEARCH_STEP);
        for (int x = -steps; x <= steps; x++) {
            for (int z = -steps; z <= steps; z++) {
                double side = x * SLOT_SEARCH_STEP;
                double behind = z * SLOT_SEARCH_STEP;
                if (side * side + behind * behind <= SLOT_SEARCH_RADIUS * SLOT_SEARCH_RADIUS) {
                    offsets.add(new double[]{side, behind});
                }
            }
        }
        offsets.sort(Comparator.comparingDouble(offset -> offset[0] * offset[0] + offset[1] * offset[1]));
        return offsets;
    }

    // Moves the mob to a free spot with a floor near the given height, so it does not suffocate
    private static boolean tryPlace(ServerLevel level, Mob mob, Vec3 pos, int baseY) {
        for (int offset : Y_OFFSETS) {
            BlockPos blockPos = BlockPos.containing(pos.x, baseY + offset, pos.z);
            if (!level.hasChunkAt(blockPos) || !level.getWorldBorder().isWithinBounds(blockPos)) return false;

            double floor = level.getBlockFloorHeight(blockPos);
            if (!DismountHelper.isBlockFloorValid(floor)) continue;

            mob.moveTo(pos.x, blockPos.getY() + floor, pos.z, 0.0F, 0.0F);
            if (level.noCollision(mob) && !level.containsAnyLiquid(mob.getBoundingBox())) {
                return true;
            }
        }
        return false;
    }

    private static void addBand(ServerLevel level, Player player, Cornelius cornelius, List<VillageTrotterEntity> trotters) {
        for (VillageTrotterEntity trotter : trotters) {
            trotter.setCornelius(cornelius);
            cornelius.setVillageTrotter(trotter.getVillageTrotterType(), trotter.getUUID());
        }
        cornelius.setDespawnDelay(Cornelius.DESPAWN_DELAY);

        spawn(level, player, cornelius);
        trotters.forEach(trotter -> spawn(level, player, trotter));
    }

    private static void spawn(ServerLevel level, Player player, Mob mob) {
        // Everyone looks at the player
        float yaw = (float) (Mth.atan2(player.getZ() - mob.getZ(), player.getX() - mob.getX()) * Mth.RAD_TO_DEG) - 90.0F;
        mob.moveTo(mob.getX(), mob.getY(), mob.getZ(), yaw, 0.0F);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);

        EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null);
        level.addFreshEntity(mob);
        level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY(), mob.getZ(), 30, 0.1, 0.5, 0.1, 0.3);
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), ModSounds.WOW.get(), mob.getSoundSource(), 1.0F, 1.0F);
    }
}
