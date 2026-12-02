package com.mizi.miztinker.client.hud;

import com.mizi.miztinker.config.MiztinkerClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** One client render entry point for every registered modifier HUD. */
@Mod.EventBusSubscriber(modid = "miztinker", value = Dist.CLIENT)
public final class ModifierHuds {
    private static final Map<ResourceLocation, HudPanel<?>> PANELS = new LinkedHashMap<>();
    private static boolean registrationFinished;
    private ModifierHuds() {}

    public static void register(String name, HudPanel<?> panel) {
        register(ResourceLocation.fromNamespaceAndPath("miztinker", name), panel);
    }

    public static void register(ResourceLocation id, HudPanel<?> panel) {
        if (registrationFinished) throw new IllegalStateException("Register HUDs in ClientModEvents.registerHudPanels before the client config is built");
        if (PANELS.putIfAbsent(id, java.util.Objects.requireNonNull(panel)) != null) {
            throw new IllegalArgumentException("Duplicate modifier HUD: " + id);
        }
    }

    /** Freeze registration so every HUD has a generated config entry, including future additions. */
    public static Map<ResourceLocation, HudLayout.Spec> finishRegistration() {
        registrationFinished = true;
        var layouts = new LinkedHashMap<ResourceLocation, HudLayout.Spec>();
        PANELS.forEach((id, panel) -> layouts.put(id, panel.layout));
        return Collections.unmodifiableMap(layouts);
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || minecraft.options.hideGui) return;
        var frames = new ArrayList<HudPanel.Frame<?>>();
        var layouts = new ArrayList<HudLayout.Spec>();
        for (var entry : PANELS.entrySet()) {
            HudPanel<?> panel = entry.getValue();
            var frame = panel.prepare(minecraft);
            if (frame != null) {
                frames.add(frame);
                layouts.add(panel.layout.withAnchor(MiztinkerClientConfig.hudAnchor(entry.getKey(), panel.layout.anchor())));
            }
        }
        var graphics = event.getGuiGraphics();
        var bounds = HudLayout.arrange(graphics.guiWidth(), graphics.guiHeight(), layouts);
        for (int i = 0; i < frames.size(); i++) frames.get(i).draw(graphics, minecraft, bounds.get(i));
    }
}
