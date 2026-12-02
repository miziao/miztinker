package com.mizi.miztinker.util;

import com.mizi.miztinker.network.MiztinkerNetwork;
import com.mizi.miztinker.network.packets.LaserBeamPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Server API: sends visual parameters only; creates no server entity or damage event. */
public final class LaserBeams {
    public static final int MAX_LIFETIME = 1200;
    public static final double MAX_LENGTH = 1024;
    public static final double VIEW_DISTANCE = 128;

    private LaserBeams() {}

    /** Respect an entity's death contract; some damage receivers intentionally keep zero health. */
    public static boolean canHit(LivingEntity target) {
        return !target.isRemoved() && !target.isDeadOrDying();
    }

    public static UUID show(ServerLevel level, Vec3 start, Vec3 end, LaserBeamStyle style, int ticks) {
        UUID id = UUID.randomUUID();
        update(level, id, start, end, style, ticks);
        return id;
    }

    /** Reuse the ID to move/recolor a beam and refresh its lifetime without accumulating entities. */
    public static void update(ServerLevel level, UUID id, Vec3 start, Vec3 end,
                              LaserBeamStyle style, int ticks) {
        LaserBeamPacket packet = new LaserBeamPacket(level.dimension().location(), id, start, end, style, ticks);
        if (packet.ticks() == 0) {
            remove(level, id);
            return;
        }
        double range = VIEW_DISTANCE + packet.style().radius();
        for (ServerPlayer player : level.players()) {
            if (distanceToSegmentSqr(player.getEyePosition(), packet.start(), packet.end()) <= range * range) {
                MiztinkerNetwork.sendToPlayer(packet, player);
            }
        }
    }

    public static void remove(ServerLevel level, UUID id) {
        LaserBeamPacket packet = LaserBeamPacket.removal(level.dimension().location(), id);
        for (ServerPlayer player : level.players()) MiztinkerNetwork.sendToPlayer(packet, player);
    }

    public static boolean validPosition(Vec3 point) {
        return point != null && Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z)
                && Math.abs(point.x) <= 30_000_000 && Math.abs(point.y) <= 30_000_000
                && Math.abs(point.z) <= 30_000_000;
    }

    public static Vec3 limitEnd(Vec3 start, Vec3 end) {
        Vec3 delta = end.subtract(start);
        return delta.lengthSqr() > MAX_LENGTH * MAX_LENGTH
                ? start.add(delta.normalize().scale(MAX_LENGTH)) : end;
    }

    /** Segment distance, including both end caps, useful for visibility and future range calculations. */
    public static double distanceToSegmentSqr(Vec3 point, Vec3 start, Vec3 end) {
        Vec3 delta = end.subtract(start);
        double lengthSqr = delta.lengthSqr();
        if (lengthSqr < 1.0e-12) return point.distanceToSqr(start);
        double t = Mth.clamp(point.subtract(start).dot(delta) / lengthSqr, 0, 1);
        return point.distanceToSqr(start.add(delta.scale(t)));
    }
}
