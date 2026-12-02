package com.mizi.miztinker.config;

import com.mizi.miztinker.client.ClientModEvents;
import com.mizi.miztinker.client.hud.HudLayout.Anchor;
import com.mizi.miztinker.client.hud.ModifierHuds;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Client-only settings. Add future client options here, separate from the common/server config. */
public final class MiztinkerClientConfig {
    public static final String FILE_NAME = "miztinker-client.toml";
    public static final ForgeConfigSpec SPEC;
    private static final Map<ResourceLocation, ForgeConfigSpec.ConfigValue<String>> HUD_POSITIONS = new LinkedHashMap<>();

    static {
        ClientModEvents.registerHudPanels();
        var builder = new ForgeConfigSpec.Builder();
        String choices = Arrays.stream(Anchor.values())
                .map(anchor -> anchor.label() + " " + anchor.configName()).collect(Collectors.joining(" / "));
        builder.comment("客户端 UI 设置，仅影响本机显示。Client-side HUD settings.").push("hud");
        builder.comment("按已注册的 UI 自动生成；新增 UI 会自动补齐，已有位置会保留。",
                "仅填写下面的英文位置名称。").push("positions");
        ModifierHuds.finishRegistration().forEach((id, layout) -> HUD_POSITIONS.put(id, builder
                .comment("UI: " + id, "位置选项: " + choices)
                .define(List.of(id.toString()), layout.anchor().configName(),
                        value -> value instanceof String name && Anchor.fromConfig(name) != null)));
        builder.pop(2);
        // Future client settings can be defined here, outside the HUD positions section.
        SPEC = builder.build();
    }

    private MiztinkerClientConfig() {}

    public static Anchor hudAnchor(ResourceLocation id, Anchor fallback) {
        var value = HUD_POSITIONS.get(id);
        if (value == null || !SPEC.isLoaded()) return fallback;
        Anchor anchor = Anchor.fromConfig(value.get());
        return anchor == null ? fallback : anchor;
    }
}
