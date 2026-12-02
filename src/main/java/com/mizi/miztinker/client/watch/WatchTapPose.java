package com.mizi.miztinker.client.watch;

import com.mizi.miztinker.util.WatchTransformationSequence;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Rigid Minecraft arms: meet in front of the torso without bending elbows or reaching around the head. */
public final class WatchTapPose {
    public record Frame(Quaternionf right, Quaternionf left, float weight, Vector3f offset) {}
    private static final float PALM_Y = 9;
    private WatchTapPose() {}

    public static HumanoidArm watchArm(InteractionHand hand, HumanoidArm mainArm) {
        return hand == InteractionHand.MAIN_HAND ? mainArm : mainArm.getOpposite();
    }

    public static void firstPersonSpace(PoseStack poses) {
        poses.translate(0, -0.2, -0.2);
        poses.mulPose(Axis.XP.rotationDegrees(35));
        poses.scale(-1, -1, 1);
    }

    public static Frame sample(float tick, boolean slim, HumanoidArm watchArm, Vector3fc rightPivot, Vector3fc leftPivot) {
        int side = watchArm == HumanoidArm.RIGHT ? -1 : 1;
        Vector3fc watchPivot = watchArm == HumanoidArm.RIGHT ? rightPivot : leftPivot;
        Vector3fc slapPivot = watchArm == HumanoidArm.RIGHT ? leftPivot : rightPivot;
        float faceX = TinkerWatchGeometry.center(slim, watchArm)
                + side * (TinkerWatchGeometry.armWidth(slim) / 2 + TinkerWatchGeometry.DIAL_OFFSET);
        Vector3f dial = new Vector3f(faceX, TinkerWatchGeometry.DIAL_Y, 0);
        Vector3f palm = new Vector3f(TinkerWatchGeometry.center(slim, watchArm.getOpposite()), PALM_Y, 2);
        Vector3f between = new Vector3f(slapPivot).sub(watchPivot);
        float distance = between.length();
        Vector3f across = new Vector3f(between).div(distance);
        Vector3f down = new Vector3f(0, 1, 0).fma(-across.y, across).normalize();
        Vector3f forward = new Vector3f(across).cross(down).mul(side);
        // Keep the gesture below the shoulders, rolling the dial up instead of turning it toward the camera.
        float contactY = 2;
        float along = (dial.lengthSquared() - palm.lengthSquared() + distance * distance) / (2 * distance);
        float reach = (float) Math.sqrt(Math.max(0, dial.lengthSquared() - along * along - contactY * contactY));
        Vector3f contact = new Vector3f(across).mul(along).fma(contactY, down).fma(reach, forward);
        Quaternionf watch = orient(dial, contact, new Vector3f(side, 0, 0), new Vector3f(0, -1, 0.25F));
        Vector3f normal = watch.transform(new Vector3f(side, 0, 0));
        Quaternionf slap = orient(palm, new Vector3f(contact).sub(between), new Vector3f(0, 0, 1), normal.negate());
        float lift = tick < 8 ? 0.34F : tick < WatchTransformationSequence.CONTACT_TICK
                ? 0.34F * (1 - smooth((tick - 8) / (WatchTransformationSequence.CONTACT_TICK - 8)))
                : 0.30F * smooth((tick - WatchTransformationSequence.CONTACT_TICK) / 3);
        slap.rotateLocalX(-lift);
        float weight = smooth((tick - 2) / 4) * (1 - smooth((tick - 18) / 6));
        // Establish clearance before lifting; restore shoulder pivots only after lowering the arms.
        float clearance = smooth(tick / 2) * (1 - smooth((tick - 24) / (WatchTransformationSequence.DURATION_TICKS - 24)));
        Vector3f offset = new Vector3f(0, 2.5F * clearance, -clearance);
        return watchArm == HumanoidArm.RIGHT ? new Frame(watch, slap, weight, offset) : new Frame(slap, watch, weight, offset);
    }

    private static Quaternionf orient(Vector3fc local, Vector3fc target, Vector3fc localNormal, Vector3fc targetNormal) {
        Vector3f a = new Vector3f(local).normalize(), b = new Vector3f(target).normalize();
        Vector3f c = new Vector3f(localNormal).fma(-a.dot(localNormal), a).normalize();
        Vector3f d = new Vector3f(targetNormal).fma(-b.dot(targetNormal), b).normalize();
        Matrix3f source = new Matrix3f(a, c, new Vector3f(a).cross(c)).transpose();
        Matrix3f destination = new Matrix3f(b, d, new Vector3f(b).cross(d));
        return new Quaternionf().setFromNormalized(destination.mul(source));
    }

    /** Extract ModelPart's Z/Y/X rotation explicitly: JOML 1.10.5's quaternion ZYX helper miscalculates X. */
    static Vector3f modelAngles(Quaternionfc rotation) {
        Matrix3f matrix = new Matrix3f().rotation(rotation);
        float y = (float) Math.asin(Math.max(-1, Math.min(1, -matrix.m02())));
        if (Math.abs(matrix.m02()) > 0.999999F)
            return new Vector3f((float) Math.atan2(-matrix.m21(), matrix.m11()), y, 0);
        return new Vector3f((float) Math.atan2(matrix.m12(), matrix.m22()), y,
                (float) Math.atan2(matrix.m01(), matrix.m00()));
    }

    private static float smooth(float value) {
        float t = Math.max(0, Math.min(1, value));
        return t * t * (3 - 2 * t);
    }
}
