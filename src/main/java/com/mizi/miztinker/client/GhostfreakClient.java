package com.mizi.miztinker.client;

import com.mizi.miztinker.util.GhostfreakState;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = "miztinker", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class GhostfreakClient {
    private static final Map<RenderType, RenderType> TRANSLUCENT_TYPES = new HashMap<>();

    private GhostfreakClient() {}

    /** Keep each layer's original shader/texture/lighting, enabling alpha blending for its vertices. */
    public static MultiBufferSource buffers(AbstractClientPlayer player, MultiBufferSource source) {
        if (!GhostfreakState.isEffective(player)) return source;
        return type -> new FadedConsumer(source.getBuffer(TRANSLUCENT_TYPES.computeIfAbsent(type, GhostRenderType::new)));
    }

    private static final class GhostRenderType extends RenderType {
        GhostRenderType(RenderType original) {
            super("miztinker_ghostfreak", original.format(), original.mode(), original.bufferSize(),
                    original.affectsCrumbling(), true, () -> {
                        original.setupRenderState();
                        RenderSystem.enableBlend();
                        RenderSystem.defaultBlendFunc();
                    }, () -> {
                        original.clearRenderState();
                        RenderSystem.disableBlend();
                    });
        }
    }

    private record FadedConsumer(VertexConsumer target) implements VertexConsumer {
        @Override public VertexConsumer vertex(double x, double y, double z) { target.vertex(x, y, z); return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { target.color(r, g, b, a / 2); return this; }
        @Override public VertexConsumer uv(float u, float v) { target.uv(u, v); return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { target.overlayCoords(u, v); return this; }
        @Override public VertexConsumer uv2(int u, int v) { target.uv2(u, v); return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { target.normal(x, y, z); return this; }
        @Override public void endVertex() { target.endVertex(); }
        @Override public void defaultColor(int r, int g, int b, int a) { target.defaultColor(r, g, b, a / 2); }
        @Override public void unsetDefaultColor() { target.unsetDefaultColor(); }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { GhostfreakState.clearClient(); }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) GhostfreakState.clearClient();
    }
}
