package com.mizi.miztinker.util;

import com.mizi.miztinker.miztinker;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = miztinker.MODID)
public class ChlorophyteHomingHandler {
    private static final String KEY_ACTIVE = "miztinker:chlorophyte_active";
    private static final String KEY_LEVEL = "miztinker:chlorophyte_level";
    private static final String KEY_TICKS = "miztinker:chlorophyte_ticks";
    private static final String KEY_OWNER = "miztinker:chlorophyte_owner";
    private static final String KEY_TARGET = "miztinker:chlorophyte_target";

    public static final int TICKS_PER_LEVEL = 80;
    public static final double RANGE_PER_LEVEL = 12.0D;
    public static final double TURN_STRENGTH_PER_LEVEL = 0.16D;
    private static final double SPEED_RANGE_FACTOR = 6.0D;
    private static final double CLOSE_SNAP_TICKS = 3.0D;
    private static final int RETARGET_INTERVAL = 5;
    private static final double MIN_MOTION_SQR = 1.0E-6D;

    private static final Map<Level, Set<Integer>> TRACKED_PROJECTILES = new HashMap<>();

    private ChlorophyteHomingHandler() {
    }

    public static void activate(Projectile projectile, LivingEntity shooter, int level) {
        int effectiveLevel = Math.max(1, level);
        CompoundTag data = projectile.getPersistentData();
        data.putBoolean(KEY_ACTIVE, true);
        data.putInt(KEY_LEVEL, effectiveLevel);
        data.putInt(KEY_TICKS, TICKS_PER_LEVEL * effectiveLevel);
        data.remove(KEY_TARGET);
        if (shooter != null) {
            data.putString(KEY_OWNER, shooter.getUUID().toString());
        }
        track(projectile);
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof Projectile projectile && isActive(projectile)) {
            track(projectile);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.START || event.level.isClientSide || !(event.level instanceof ServerLevel serverLevel)) {
            return;
        }

        Set<Integer> tracked = TRACKED_PROJECTILES.get(serverLevel);
        if (tracked == null || tracked.isEmpty()) {
            return;
        }

        Iterator<Integer> iterator = tracked.iterator();
        while (iterator.hasNext()) {
            Entity entity = serverLevel.getEntity(iterator.next());
            if (!(entity instanceof Projectile projectile) || !tickProjectile(projectile)) {
                iterator.remove();
            }
        }
        if (tracked.isEmpty()) {
            TRACKED_PROJECTILES.remove(serverLevel);
        }
    }

    private static boolean tickProjectile(Projectile projectile) {
        CompoundTag data = projectile.getPersistentData();
        if (!data.getBoolean(KEY_ACTIVE) || projectile.isRemoved()) {
            cleanup(projectile);
            return false;
        }

        Vec3 motion = projectile.getDeltaMovement();
        if (motion.lengthSqr() <= MIN_MOTION_SQR) {
            cleanup(projectile);
            return false;
        }

        int ticks = data.getInt(KEY_TICKS);
        if (ticks <= 0) {
            cleanup(projectile);
            return false;
        }
        data.putInt(KEY_TICKS, ticks - 1);

        int level = Math.max(1, data.getInt(KEY_LEVEL));
        double speed = motion.length();
        double range = RANGE_PER_LEVEL * level + speed * SPEED_RANGE_FACTOR;
        LivingEntity target = findTarget(projectile, data, range);
        if (target == null) {
            return true;
        }

        Vec3 desired = getAimPoint(projectile, target, speed).subtract(projectile.position());
        if (desired.lengthSqr() <= 1.0E-6D) {
            return true;
        }

        projectile.setDeltaMovement(steerToward(motion, desired, speed, level));
        projectile.hasImpulse = true;
        return true;
    }

    private static Vec3 getAimPoint(Projectile projectile, LivingEntity target, double speed) {
        Vec3 targetPoint = target.getBoundingBox().getCenter();
        if (speed > 1.0E-4D) {
            double leadTicks = Mth.clamp(targetPoint.distanceTo(projectile.position()) / speed, 0.0D, 4.0D);
            targetPoint = targetPoint.add(target.getDeltaMovement().scale(leadTicks));
        }
        return targetPoint;
    }

    private static Vec3 steerToward(Vec3 motion, Vec3 desired, double speed, int level) {
        Vec3 desiredDirection = desired.normalize();
        Vec3 currentDirection = motion.normalize();
        double distance = desired.length();
        double closingSpeed = motion.dot(desiredDirection);
        double turnStrength = TURN_STRENGTH_PER_LEVEL * level + speed / Math.max(distance, 0.25D);

        if (closingSpeed <= speed * 0.25D) {
            turnStrength = Math.max(turnStrength, 0.75D);
        }
        if (distance <= speed * CLOSE_SNAP_TICKS) {
            turnStrength = Math.max(turnStrength, 0.95D);
        }

        turnStrength = Mth.clamp(turnStrength, 0.16D, 1.0D);
        Vec3 steeredDirection = currentDirection.scale(1.0D - turnStrength).add(desiredDirection.scale(turnStrength));
        if (steeredDirection.lengthSqr() <= 1.0E-6D) {
            return desiredDirection.scale(speed);
        }
        return steeredDirection.normalize().scale(speed);
    }

    private static LivingEntity findTarget(Projectile projectile, CompoundTag data, double range) {
        LivingEntity currentTarget = getStoredTarget(projectile, data, range);
        if (currentTarget != null && projectile.tickCount % RETARGET_INTERVAL != 0) {
            return currentTarget;
        }

        LivingEntity nearest = findNearestTarget(projectile, data, range);
        if (nearest != null) {
            data.putString(KEY_TARGET, nearest.getUUID().toString());
        } else {
            data.remove(KEY_TARGET);
        }
        return nearest;
    }

    private static LivingEntity getStoredTarget(Projectile projectile, CompoundTag data, double range) {
        UUID targetId = readUuid(data, KEY_TARGET);
        if (targetId == null || !(projectile.level() instanceof ServerLevel serverLevel)) {
            return null;
        }

        Entity target = serverLevel.getEntity(targetId);
        if (target instanceof LivingEntity living && isValidTarget(projectile, data, living, range)) {
            return living;
        }
        return null;
    }

    private static LivingEntity findNearestTarget(Projectile projectile, CompoundTag data, double range) {
        AABB bounds = projectile.getBoundingBox().inflate(range);
        LivingEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (LivingEntity candidate : projectile.level().getEntitiesOfClass(LivingEntity.class, bounds, target -> isValidTarget(projectile, data, target, range))) {
            double distance = candidate.distanceToSqr(projectile);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = candidate;
            }
        }
        return nearest;
    }

    private static boolean isValidTarget(Projectile projectile, CompoundTag data, LivingEntity target, double range) {
        if (!target.isAlive() || target.isRemoved() || target == projectile.getOwner()) {
            return false;
        }

        UUID ownerId = readUuid(data, KEY_OWNER);
        if (ownerId != null && ownerId.equals(target.getUUID())) {
            return false;
        }

        if (target instanceof Player player && player.isSpectator()) {
            return false;
        }

        return target.distanceToSqr(projectile) <= range * range;
    }

    private static void track(Projectile projectile) {
        TRACKED_PROJECTILES.computeIfAbsent(projectile.level(), level -> new HashSet<>()).add(projectile.getId());
    }

    private static boolean isActive(Projectile projectile) {
        return projectile.getPersistentData().getBoolean(KEY_ACTIVE);
    }

    private static void cleanup(Projectile projectile) {
        CompoundTag data = projectile.getPersistentData();
        data.remove(KEY_ACTIVE);
        data.remove(KEY_LEVEL);
        data.remove(KEY_TICKS);
        data.remove(KEY_OWNER);
        data.remove(KEY_TARGET);
    }

    private static UUID readUuid(CompoundTag data, String key) {
        if (!data.contains(key, Tag.TAG_STRING)) {
            return null;
        }
        try {
            return UUID.fromString(data.getString(key));
        } catch (IllegalArgumentException ignored) {
            data.remove(key);
            return null;
        }
    }
}
