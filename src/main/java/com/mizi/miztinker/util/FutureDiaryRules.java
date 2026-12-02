package com.mizi.miztinker.util;

import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.function.BiPredicate;

/** Shared combat constants and bounded, world-independent dodge planning. */
public final class FutureDiaryRules {
    public static final float DAMAGE_MULTIPLIER = 5;
    public static final float DEAD_END_CHANCE = 0.001f;
    public static final int DODGE_INTERVAL_TICKS = 4;
    public static final int TRAIL_TICKS = 60;
    public static final int TRAIL_HOLD_TICKS = 20;
    public static final int TRAIL_COPIES = 5;
    public static final double MAX_DISTANCE = 1.8;
    private static final double PATH_STEP = 0.2;

    private FutureDiaryRules() {}

    public static float amplify(float damage, boolean active) {
        if (!active || damage <= 0 || Float.isNaN(damage)) return damage;
        return (float) Math.min(Float.MAX_VALUE, (double) damage * DAMAGE_MULTIPLIER);
    }

    public static boolean isDeadEndRoll(float roll) {
        return roll >= 0 && roll < DEAD_END_CHANCE;
    }

    public static float trailAlpha(double age, int copy) {
        if (age < 0 || age >= TRAIL_TICKS) return 0;
        float fade = (float) Math.max(0, age - TRAIL_HOLD_TICKS) / (TRAIL_TICKS - TRAIL_HOLD_TICKS);
        float remaining = 1 - fade * fade * (3 - 2 * fade);
        return (0.85f - copy * 0.06f) * remaining;
    }

    /** Prefer side steps, then diagonals away from the attack. Never cross an unsafe point. */
    public static Optional<Vec3> findDodge(Vec3 start, Vec3 away, boolean leftFirst,
                                          BiPredicate<Vec3, Vec3> safeSegment) {
        double length = Math.hypot(away.x, away.z);
        if (!Double.isFinite(length) || length < 1.0e-6) return Optional.empty();
        Vec3 back = new Vec3(away.x / length, 0, away.z / length);
        Vec3 side = new Vec3(-back.z, 0, back.x).scale(leftFirst ? 1 : -1);
        Vec3[] directions = {side, side.scale(-1), back.add(side).normalize(),
                back.subtract(side).normalize(), back};
        for (double distance : new double[]{MAX_DISTANCE, 1.2, 0.6}) {
            for (Vec3 direction : directions) {
                int steps = (int) Math.ceil(distance / PATH_STEP);
                boolean clear = true;
                Vec3 previous = start;
                for (int step = 1; step <= steps; step++) {
                    Vec3 next = start.add(direction.scale(distance * step / steps));
                    if (!safeSegment.test(previous, next)) {
                        clear = false;
                        break;
                    }
                    previous = next;
                }
                if (clear) return Optional.of(start.add(direction.scale(distance)));
            }
        }
        return Optional.empty();
    }
}
