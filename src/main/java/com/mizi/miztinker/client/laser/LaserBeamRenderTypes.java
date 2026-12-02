package com.mizi.miztinker.client.laser;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Keep a continuous alpha-blended core, with additive energy that brightens rather than darkens it. */
final class LaserBeamRenderTypes extends RenderType {
    static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");
    static final ResourceLocation PLASMA_TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/guardian_beam.png");
    static final RenderType CORE = RenderType.entityTranslucentEmissive(WHITE, false);
    static final RenderType PLASMA = additive("miztinker_laser_plasma", PLASMA_TEXTURE);
    static final RenderType GLOW = additive("miztinker_laser_glow", WHITE);

    private LaserBeamRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size,
                                 boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    private static RenderType additive(String name, ResourceLocation texture) {
        return create(name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false,
                CompositeState.builder()
                        .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                        .setTextureState(new TextureStateShard(texture, false, false))
                        // SRC_ALPHA + ONE: brightness follows opacity and the BFG fade-out.
                        .setTransparencyState(LIGHTNING_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setOverlayState(OVERLAY)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));
    }
}
