package com.mizi.miztinker.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.util.function.Function;

/** Grayscale skin rendering scoped to Future Diary's frozen models. */
@Mod.EventBusSubscriber(modid = "miztinker", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class FutureDiaryAfterimageRenderType extends RenderType {
    private static ShaderInstance shader;
    private static final ShaderStateShard GRAYSCALE_SHADER = new ShaderStateShard(() -> shader);
    private static final Function<ResourceLocation, RenderType> TYPES = Util.memoize(skin ->
            create("miztinker_future_diary_afterimage", DefaultVertexFormat.NEW_ENTITY,
                    VertexFormat.Mode.QUADS, 1536, true, true, CompositeState.builder()
                            .setShaderState(GRAYSCALE_SHADER)
                            .setTextureState(new TextureStateShard(skin, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setLightmapState(LIGHTMAP)
                            .setOverlayState(OVERLAY)
                            // Ghosts test against walls but must not hide later ghosts by writing depth.
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)));

    private FutureDiaryAfterimageRenderType(String name, VertexFormat format, VertexFormat.Mode mode,
                                            int size, boolean crumbling, boolean sort,
                                            Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    public static RenderType forSkin(ResourceLocation skin) {
        return TYPES.apply(skin);
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath("miztinker", "future_diary_afterimage"), DefaultVertexFormat.NEW_ENTITY),
                instance -> shader = instance);
    }
}
