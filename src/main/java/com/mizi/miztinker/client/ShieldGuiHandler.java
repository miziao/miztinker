package com.mizi.miztinker.client;

import com.mizi.miztinker.modifier.modifiers.EquivalentArmor;
import com.mizi.miztinker.client.hud.HudLayout.Anchor;
import com.mizi.miztinker.client.hud.HudPanel;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public final class ShieldGuiHandler {
    public static final HudPanel<State> PANEL = HudPanel.builder(136, 52, ShieldGuiHandler::state)
            .anchor(Anchor.BOTTOM_RIGHT).margin(12, 52)
            .screenBands(2, State::warningColor)
            .rect(2, 0, 134, 52, 0xFF000000)
            .rect(3, 1, 132, 50, 0xFF333333)
            .rect(4, 2, 130, 48, 0xDD111111)
            .rect(0, 2, 3, 48, 0xFF000000)
            .rect(1, 3, 1, 46, State::accent)
            .text(9, 7, 120, state -> Component.translatable("gui.miztinker.emc_shield.title").withStyle(ChatFormatting.RED), 0xFFFFFF, true)
            .text(12, 19, 114, State::status, state -> state.cooldown > 0 ? 0xFF5555 : 0x00FFFF, false)
            .rect(11, 31, 112, 7, 0xFF000000)
            .bar(12, 32, 110, 5, state -> state.maximum > 0 ? state.current / state.maximum : 0,
                    0xFF222222, State::accent, State::glowColor)
            .text(12, 40, 114, state -> Component.translatable("gui.miztinker.emc_shield.value",
                    (int) Math.ceil(state.current), (int) state.maximum).withStyle(ChatFormatting.GRAY), 0xCCCCCC, false)
            .build();

    private ShieldGuiHandler() {}

    private static State state(Minecraft mc) {
        int totalLevel = EquivalentArmor.getTotalLevel(mc.player);
        if (totalLevel <= 0) return null;
        float maxShield = totalLevel * 2000.0f;
        CompoundTag data = mc.player.getPersistentData().getCompound(EquivalentArmor.SHIELD_NBT);
        float currentShield = data.contains(EquivalentArmor.SHIELD_VAL) ? data.getFloat(EquivalentArmor.SHIELD_VAL) : maxShield;
        currentShield = Mth.clamp(currentShield, 0.0f, maxShield);
        int cooldown = Math.max(data.getInt(EquivalentArmor.SHIELD_COOLDOWN), 0);

        return new State(currentShield, maxShield, cooldown, mc.level.getGameTime());
    }

    private record State(float current, float maximum, int cooldown, long time) {
        int accent() { return cooldown > 0 ? 0xFF990000 : 0xFF00E6E6; }
        int glowColor() { return ((int) (80 + 40 * Math.sin(time * 0.1)) << 24) | 0xFFFFFF; }
        int warningColor() {
            return cooldown > 0 ? ((int) (25 + Math.abs(Math.sin(time * 0.2)) * 40) << 24) | 0x660000 : 0;
        }
        Component status() {
            return Component.literal("\u00A7l> \u00A7r").append(Component.translatable(cooldown > 0
                    ? "gui.miztinker.emc_shield.recharging" : "gui.miztinker.emc_shield.stable"));
        }
    }
}
