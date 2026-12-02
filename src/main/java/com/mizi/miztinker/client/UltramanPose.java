package com.mizi.miztinker.client;

import com.mizi.miztinker.util.UltramanCharge;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Shoulder + elbow keyframes in vanilla model space (pixels, Y down, forward -Z). */
public final class UltramanPose {
    public static final float ELBOW_Y = 4.0F;

    public record Arm(Quaternionf shoulder, Quaternionf forearm) {
        static Arm directions(float x, float y, float z, float handX, float handY, float handZ) {
            Vector3f upper = new Vector3f(x, y, z).normalize();
            Vector3f lower = new Vector3f(handX, handY, handZ).normalize();
            Quaternionf shoulder = new Quaternionf().rotationTo(new Vector3f(0, 1, 0), upper);
            Quaternionf wrist = new Quaternionf().rotationTo(new Vector3f(0, 1, 0), lower);
            return new Arm(shoulder, new Quaternionf(shoulder).conjugate().mul(wrist));
        }

        Arm interpolate(Arm next, float t) {
            return new Arm(new Quaternionf(shoulder).slerp(next.shoulder, t), new Quaternionf(forearm).slerp(next.forearm, t));
        }
    }

    public record Frame(int tick, Arm right, Arm left) {}

    // Chest gather, rising sweep, open arms, draw back, then the crossed Evol-Ray stance.
    private static final Frame[] FRAMES = {
            new Frame(0, arm(0, 4, 0, 0, 6, 0), arm(0, 4, 0, 0, 6, 0)),
            new Frame(16, arm(2, 2, -2, 3, -3, -3), arm(-2, 2, -2, -3, -3, -3)),
            new Frame(36, arm(-3, -2, -1, 0, -5, -2), arm(3, -2, -1, 0, -5, -2)),
            new Frame(56, arm(-4, 0, -1, -5, -1, -2), arm(4, 0, -1, 5, -1, -2)),
            new Frame(78, arm(1, 3, -2, 2, -5, -2), arm(-1, 3, -2, -4, -2, -3)),
            // Right forearm upright; left forearm horizontal, slightly in front of it.
            new Frame(UltramanCharge.CHARGE_TICKS, arm(3, 1.5F, -2.2F, 0, -6, 0),
                    arm(-1.5F, 1, -3.4F, -6, 0, 0))
    };

    private UltramanPose() {}

    private static Arm arm(float x, float y, float z, float hx, float hy, float hz) {
        return Arm.directions(x, y, z, hx, hy, hz);
    }

    public static Frame sample(float tick) {
        if (tick <= 0) return FRAMES[0];
        for (int i = 1; i < FRAMES.length; i++) {
            Frame next = FRAMES[i];
            if (tick <= next.tick) {
                Frame previous = FRAMES[i - 1];
                float t = (tick - previous.tick) / (next.tick - previous.tick);
                t = t * t * (3 - 2 * t);
                return new Frame((int) tick, previous.right.interpolate(next.right, t), previous.left.interpolate(next.left, t));
            }
        }
        return FRAMES[FRAMES.length - 1];
    }
}
