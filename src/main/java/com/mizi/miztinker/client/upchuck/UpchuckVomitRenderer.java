package com.mizi.miztinker.client.upchuck;

import com.mizi.miztinker.network.packets.UpchuckVomitPacket;
import com.mizi.miztinker.util.UpchuckGeometry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Connected, moving green lobes rather than a rigid laser or server-side projectiles. */
final class UpchuckVomitRenderer {
    private static final RenderType TYPE = RenderType.entityTranslucentEmissive(
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png"), false);

    static void render(UpchuckVomitPacket stream, float time, Vec3 camera, PoseStack pose, MultiBufferSource buffers) {
        Vec3 direction = stream.end().subtract(stream.start());
        float length = (float) direction.length();
        if (!(length > 0.0001F) || !Float.isFinite(length)) return;
        direction = direction.normalize();
        pose.pushPose();
        pose.translate(stream.start().x - camera.x, stream.start().y - camera.y, stream.start().z - camera.z);
        pose.mulPose(new Quaternionf().rotationTo(0, 0, 1, (float) direction.x, (float) direction.y, (float) direction.z));
        VertexConsumer vertices = buffers.getBuffer(TYPE);
        int segments = Math.max(4, Math.min(48, (int) Math.ceil(length * 5)));
        for (int i = 0; i < segments; i++) {
            float z0 = length * i / segments, z1 = length * (i + 1) / segments;
            float r0 = radius(z0, time), r1 = radius(z1, time);
            for (int side = 0; side < 8; side++) {
                double a = side * Math.PI / 4, b = (side + 1) * Math.PI / 4;
                int green = 220 + (int) (35 * (0.5 + 0.5 * Math.cos(a)));
                point(vertices, pose, a, r0, z0, green);
                point(vertices, pose, b, r0, z0, green);
                point(vertices, pose, b, r1, z1, green);
                point(vertices, pose, a, r1, z1, green);
                if (i == segments - 1) {
                    point(vertices, pose, 0, 0, z1, 255);
                    point(vertices, pose, a, r1, z1, green);
                    point(vertices, pose, b, r1, z1, green);
                    point(vertices, pose, 0, 0, z1, 255);
                }
            }
        }
        pose.popPose();
    }
    private static float radius(float z, float time) {
        return UpchuckGeometry.STREAM_RADIUS * (0.65F + 0.35F * (float) Math.pow(0.5 + 0.5 * Math.sin(z * 12 - time * 1.4), 2));
    }
    private static void point(VertexConsumer vertices, PoseStack pose, double angle, float radius, float z, int green) {
        vertices.vertex(pose.last().pose(), (float) Math.cos(angle) * radius, (float) Math.sin(angle) * radius, z)
                .color(100, green, 24, 235).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0)
                .normal(pose.last().normal(), 0, 0, 1).endVertex();
    }
}
