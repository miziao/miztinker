package com.mizi.miztinker.client.watch;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.world.entity.HumanoidArm;

import java.util.List;

/** Coordinates are in vanilla player-model pixels, relative to the arm pivot. */
public final class TinkerWatchGeometry {
    public static final float DIAL_Y = 7.5F, DIAL_OFFSET = 0.7F;
    public record Box(float x0, float y0, float z0, float x1, float y1, float z1) {}
    private TinkerWatchGeometry() {}
    public static float armWidth(boolean slim) { return slim ? 3 : 4; }
    public static float center(boolean slim, HumanoidArm arm) {
        return (arm == HumanoidArm.RIGHT ? -1 : 1) * (armWidth(slim) / 2 - 1);
    }
    /** The back of either wrist is the arm's outer X face, including in the native first-person punch pose. */
    public static void poseDial(PoseStack pose, boolean slim, HumanoidArm arm) {
        int side = arm == HumanoidArm.RIGHT ? -1 : 1;
        pose.translate(side * (armWidth(slim) / 2 + DIAL_OFFSET) / 16, DIAL_Y / 16, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-side * 90));
        pose.scale(0.5F, -0.5F, -0.5F);
        pose.translate(-0.5F, -0.5F, -0.5F);
    }
    public static List<Box> cuff(boolean slim) {
        float edge = armWidth(slim) / 2 + 0.4F;
        return List.of(new Box(-edge, 6.2F, -2.5F, edge, 8.6F, -2.2F),
                new Box(-edge, 6.2F, 2.2F, edge, 8.6F, 2.5F),
                new Box(-edge, 6.2F, -2.2F, -edge + 0.3F, 8.6F, 2.2F),
                new Box(edge - 0.3F, 6.2F, -2.2F, edge, 8.6F, 2.2F));
    }
}
