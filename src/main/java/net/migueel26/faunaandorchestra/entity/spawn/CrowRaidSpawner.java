package net.migueel26.faunaandorchestra.entity.spawn;

import net.migueel26.faunaandorchestra.Config;
import net.migueel26.faunaandorchestra.entity.ModEntities;
import net.migueel26.faunaandorchestra.entity.custom.CrowEntity;
import net.migueel26.faunaandorchestra.util.CrowUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Every few minutes each player has a chance of getting a visit from crows,
 * if there is mature cotton around them that isn't protected by a scarecrow.
 * Raiders circle over the field, eat some cotton and leave (see CrowEatCottonGoal and CrowLeaveGoal).
 */
public class CrowRaidSpawner {
    // Search area around the player
    public static final int SEARCH_RADIUS = 32;
    // Mature cotton needed around the chosen crop for the raid to happen
    public static final int MIN_MATURE_COTTON = 4;
    public static final int FIELD_RADIUS = 8;
    // Crops checked against scarecrows before giving up
    public static final int MAX_FIELD_CANDIDATES = 3;

    public static final int MIN_RAID_SIZE = 3;
    public static final int MAX_RAID_SIZE = 4;
    // Crops each raider eats before leaving (wild crows use other values)
    public static final int MIN_RAIDER_CROPS = 3;
    public static final int MAX_RAIDER_CROPS = 5;
    // Ticks a raider waits before trying again after a player scares it (wild crows: 600)
    public static final int RAIDER_SCARED_COOLDOWN = 200;
    // Where the crows appear, relative to the field
    public static final int MIN_SPAWN_DISTANCE = 24;
    public static final int MAX_SPAWN_DISTANCE = 32;
    public static final int SPAWN_HEIGHT = 20;
    // Height of the anchor the raiders circle around, over the field
    public static final int ANCHOR_HEIGHT = 12;
    // No raid if there are already this many crows around the field
    public static final int MAX_NEARBY_CROWS = 6;

    // Ticks until the same player can get another raid (1 day)
    public static final int PLAYER_COOLDOWN = 24000;
    // Raiders that don't eat anything in this time leave (2 minutes)
    public static final int GIVE_UP_TIME = 2400;

    private static final String COOLDOWN_TAG = "faunaandorchestra:crow_raid_cooldown";

    private static int tickDelay = 0;

    public static void tick(ServerLevel level) {
        if (!Config.crowRaidsEnabled || level.dimension() != Level.OVERWORLD) return;
        if (--tickDelay > 0) return;
        tickDelay = Config.crowRaidInterval;

        // Crows only come during the day
        if (!level.isDay()) return;

        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || isOnCooldown(level, player)) continue;
            if (level.getRandom().nextDouble() >= Config.crowRaidChance) continue;

            if (trySpawnRaid(level, player)) {
                player.getPersistentData().putLong(COOLDOWN_TAG, level.getGameTime() + PLAYER_COOLDOWN);
            }
        }
    }

    public static void clear() {
        tickDelay = 0;
    }

    private static boolean isOnCooldown(ServerLevel level, ServerPlayer player) {
        return player.getPersistentData().getLong(COOLDOWN_TAG) > level.getGameTime();
    }

    private static boolean trySpawnRaid(ServerLevel level, ServerPlayer player) {
        List<BlockPos> cotton = CrowUtil.findMatureCotton(level, player.blockPosition(), SEARCH_RADIUS);
        if (cotton.size() < MIN_MATURE_COTTON) return false;

        BlockPos field = findField(level, cotton);
        if (field == null) return false;

        AABB fieldArea = new AABB(field).inflate(SEARCH_RADIUS);
        if (level.getEntitiesOfClass(CrowEntity.class, fieldArea).size() >= MAX_NEARBY_CROWS) return false;

        return spawnRaiders(level, field);
    }

    // A random unprotected crop with enough mature cotton around it
    @Nullable
    private static BlockPos findField(ServerLevel level, List<BlockPos> cotton) {
        List<BlockPos> shuffled = new ArrayList<>(cotton);
        Collections.shuffle(shuffled, new java.util.Random(level.getRandom().nextLong()));

        int checked = 0;
        for (BlockPos candidate : shuffled) {
            if (checked++ >= MAX_FIELD_CANDIDATES) break;
            long around = cotton.stream().filter(pos -> pos.closerThan(candidate, FIELD_RADIUS)).count();
            if (around >= MIN_MATURE_COTTON && !CrowUtil.isProtectedByScarecrow(level, candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private static boolean spawnRaiders(ServerLevel level, BlockPos field) {
        int size = Mth.nextInt(level.getRandom(), MIN_RAID_SIZE, MAX_RAID_SIZE);
        float angle = level.getRandom().nextFloat() * Mth.TWO_PI;
        int distance = Mth.nextInt(level.getRandom(), MIN_SPAWN_DISTANCE, MAX_SPAWN_DISTANCE);
        Vec3 spawnCenter = Vec3.atCenterOf(field).add(Mth.cos(angle) * distance, SPAWN_HEIGHT, Mth.sin(angle) * distance);
        if (!level.isLoaded(BlockPos.containing(spawnCenter))) return false;

        Vec3 anchor = Vec3.atBottomCenterOf(field).add(0, ANCHOR_HEIGHT, 0);
        SpawnGroupData groupData = null;
        int spawned = 0;

        for (int i = 0; i < size; i++) {
            CrowEntity crow = ModEntities.CROW.get().create(level);
            if (crow == null) continue;

            Vec3 pos = spawnCenter.add(level.getRandom().nextGaussian() * 1.5, level.getRandom().nextGaussian(), level.getRandom().nextGaussian() * 1.5);
            crow.moveTo(pos.x, pos.y, pos.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(crow)) continue;

            // The first one is the leader: it has to be a raider with its anchor before the others copy it
            crow.setRaider(true);
            EventHooks.finalizeMobSpawn(crow, level, level.getCurrentDifficultyAt(crow.blockPosition()), MobSpawnType.EVENT, groupData);
            if (groupData == null) {
                crow.setFlockAnchor(anchor);
                groupData = new CrowEntity.CrowGroupData(crow);
            }
            level.addFreshEntity(crow);
            spawned++;
        }
        return spawned > 0;
    }
}
