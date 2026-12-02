package com.mizi.miztinker.util;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Shared server/client mouth position; keep the near part of the stream below the first-person camera. */
public final class UpchuckGeometry {
    public static final float STREAM_RADIUS = 0.11F;
    private UpchuckGeometry() {}
    public static Vec3 mouth(Player player) {
        return mouth(player.getEyePosition(), player.getLookAngle(), player.getBbHeight());
    }
    public static Vec3 mouth(Vec3 eyes, Vec3 look, float height) {
        return eyes.add(look.scale(0.3)).add(0, -height * 0.14, 0);
    }
    public static Vec3 capturePosition(Vec3 origin, Vec3 mouth, double progress) {
        double t = Math.max(0, Math.min(1, progress));
        return origin.lerp(mouth, t * t * (3 - 2 * t)).add(0, Math.sin(Math.PI * t) * 0.2, 0);
    }
    public static float captureScale(float progress) {
        float t = Math.max(0, Math.min(1, progress));
        return 1 - 0.9F * t * t;
    }
}
