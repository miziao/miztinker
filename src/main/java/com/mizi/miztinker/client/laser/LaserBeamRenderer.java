package com.mizi.miztinker.client.laser;

import com.mizi.miztinker.entity.LaserBeamEntity;
import com.mizi.miztinker.util.LaserBeamStyle;
import com.mizi.miztinker.util.LaserBeams;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Solid luminous core, scrolling plasma and flowing filaments, all tinted from grayscale textures. */
public final class LaserBeamRenderer extends EntityRenderer<LaserBeamEntity> {
    private static final int SIDES = 8;

    public LaserBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public boolean shouldRender(LaserBeamEntity entity, Frustum frustum, double x, double y, double z) {
        double range = LaserBeams.VIEW_DISTANCE + entity.style().radius();
        return LaserBeams.distanceToSegmentSqr(new Vec3(x, y, z), entity.position(), entity.end(1)) <= range * range
                && frustum.isVisible(entity.getBoundingBoxForCulling());
    }

    @Override
    public void render(LaserBeamEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        Vec3 start = new Vec3(entity.xOld, entity.yOld, entity.zOld).lerp(entity.position(), partialTick);
        Vec3 direction = entity.end(partialTick).subtract(start);
        float length = (float) direction.length();
        int alpha = Math.round(entity.opacity(partialTick) * 255);
        if (length < 0.0001F || alpha == 0) return;
        direction = direction.scale(1 / length);
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationTo(0, 0, 1,
                (float) direction.x, (float) direction.y, (float) direction.z));
        LaserBeamStyle style = entity.style();
        float radius = entity.radius();
        // Reduce time before converting to float, avoiding UV precision loss in long-running worlds.
        float scroll = ((entity.tickCount % 160) + partialTick) * 0.025F;
        float repeats = length / Math.max(0.25F, radius * 4);
        // An unbroken grayscale core prevents transparent texture holes from hollowing out the beam.
        tube(buffers.getBuffer(LaserBeamRenderTypes.CORE), pose, style, alpha,
                radius * 0.72F, length, 0, 1, entity.rotation(), true);
        tube(buffers.getBuffer(LaserBeamRenderTypes.PLASMA), pose, style, Math.round(alpha * 0.65F),
                radius * 0.94F, length, scroll, repeats, entity.rotation(), false);
        VertexConsumer glow = buffers.getBuffer(LaserBeamRenderTypes.GLOW);
        tube(glow, pose, style, Math.round(alpha * 0.14F), radius * 0.86F, length, 0, 1, entity.rotation(), false);
        tube(glow, pose, style, Math.round(alpha * 0.06F), radius, length, 0, 1, entity.rotation(), false);
        filament(glow, pose, style, Math.round(alpha * 0.85F), radius, length,
                entity.rotation(), (entity.tickCount % 4096) + partialTick);
        pose.popPose();
    }

    private static void tube(VertexConsumer vertices, PoseStack pose, LaserBeamStyle style, int alpha,
                             float radius, float length, float scroll, float repeats, float rotation, boolean caps) {
        if (alpha == 0) return;
        for (int i = 0; i < SIDES; i++) {
            double a = rotation + Math.PI * 2 * i / SIDES;
            double b = rotation + Math.PI * 2 * (i + 1) / SIDES;
            float ax = (float) Math.cos(a) * radius, ay = (float) Math.sin(a) * radius;
            float bx = (float) Math.cos(b) * radius, by = (float) Math.sin(b) * radius;
            float u = (float) i / SIDES, v = (float) (i + 1) / SIDES;
            vertex(vertices, pose, style, alpha, ax, ay, 0, u, scroll);
            vertex(vertices, pose, style, alpha, bx, by, 0, v, scroll);
            vertex(vertices, pose, style, alpha, bx, by, length, v, scroll + repeats);
            vertex(vertices, pose, style, alpha, ax, ay, length, u, scroll + repeats);
            if (caps) {
                cap(vertices, pose, style, alpha, ax, ay, bx, by, radius, 0);
                cap(vertices, pose, style, alpha, ax, ay, bx, by, radius, length);
            }
        }
    }

    /** One bounded ribbon per entity; extra entity layers naturally give denser, interlaced energy. */
    private static void filament(VertexConsumer vertices, PoseStack pose, LaserBeamStyle style, int alpha,
                                 float radius, float length, float rotation, float time) {
        if (alpha == 0) return;
        int segments = Math.max(8, Math.min(48, (int) Math.ceil(length / Math.max(1.5F, radius * 3))));
        for (int i = 0; i < segments; i++) {
            float z0 = length * i / segments, z1 = length * (i + 1) / segments;
            double a = phase(z0, radius, rotation, time), b = phase(z1, radius, rotation, time);
            float r0 = radius * (0.86F + 0.08F * (float) Math.sin(a * 1.7));
            float r1 = radius * (0.86F + 0.08F * (float) Math.sin(b * 1.7));
            vertex(vertices, pose, style, alpha, (float) Math.cos(a - 0.09) * r0, (float) Math.sin(a - 0.09) * r0, z0, 0, 0);
            vertex(vertices, pose, style, alpha, (float) Math.cos(a + 0.09) * r0, (float) Math.sin(a + 0.09) * r0, z0, 1, 0);
            vertex(vertices, pose, style, alpha, (float) Math.cos(b + 0.09) * r1, (float) Math.sin(b + 0.09) * r1, z1, 1, 1);
            vertex(vertices, pose, style, alpha, (float) Math.cos(b - 0.09) * r1, (float) Math.sin(b - 0.09) * r1, z1, 0, 1);
        }
    }

    private static double phase(float z, float radius, float rotation, float time) {
        return rotation + z / Math.max(0.4F, radius * 5) * 2.4 + time * 0.65
                + Math.sin(z / Math.max(0.2F, radius * 2) - time * 0.45) * 0.5;
    }

    private static void cap(VertexConsumer vertices, PoseStack pose, LaserBeamStyle style, int alpha,
                            float ax, float ay, float bx, float by, float radius, float z) {
        vertex(vertices, pose, style, alpha, 0, 0, z, 0.5F, 0.5F);
        vertex(vertices, pose, style, alpha, ax, ay, z, 0.5F + ax / radius * 0.5F, 0.5F + ay / radius * 0.5F);
        vertex(vertices, pose, style, alpha, bx, by, z, 0.5F + bx / radius * 0.5F, 0.5F + by / radius * 0.5F);
        vertex(vertices, pose, style, alpha, 0, 0, z, 0.5F, 0.5F);
    }

    private static void vertex(VertexConsumer vertices, PoseStack pose, LaserBeamStyle style, int alpha,
                               float x, float y, float z, float u, float v) {
        vertices.vertex(pose.last().pose(), x, y, z)
                .color((style.color() >> 16) & 255, (style.color() >> 8) & 255, style.color() & 255,
                        alpha)
                .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0)
                .normal(pose.last().normal(), 0, 0, 1).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(LaserBeamEntity entity) {
        return LaserBeamRenderTypes.PLASMA_TEXTURE;
    }
}
