package com.mizi.miztinker.client.upchuck;

import com.mizi.miztinker.client.hud.HudLayout.Anchor;
import com.mizi.miztinker.client.hud.HudNumbers;
import com.mizi.miztinker.client.hud.HudPanel;
import com.mizi.miztinker.util.UpchuckEnergy;
import net.minecraft.network.chat.Component;

public final class UpchuckHud {
    public static final HudPanel<State> PANEL = HudPanel.<State>builder(184, 85, minecraft -> UpchuckClient.enabled
                    ? new State(UpchuckClient.units, UpchuckClient.absorptionTicks, UpchuckClient.cooldownTicks) : null)
            .anchor(Anchor.BOTTOM_LEFT).margin(12, 52)
            .rect(0, 0, 184, 85, 0xD910160D)
            .rect(0, 0, 184, 2, State::accent)
            .rect(0, 83, 184, 2, State::accent)
            .rect(0, 0, 2, 85, 0xFF35482A)
            .rect(182, 0, 2, 85, 0xFF35482A)
            .hourglass(7, 8, 22, 0xFF030603, State::accent)
            .text(36, 9, 138, state -> Component.translatable("gui.miztinker.upchuck.title"), State::accent, false)
            .text(36, 21, 138, State::status, 0xB3D6A2, false)
            .text(10, 37, 164, state -> Component.translatable("gui.miztinker.upchuck.duration", HudNumbers.format(state.units / 20)), 0xE5F5DF, false)
            .text(10, 50, 164, state -> Component.translatable("gui.miztinker.upchuck.range", HudNumbers.format(state.units * UpchuckEnergy.RANGE_PER_UNIT)), 0xE5F5DF, false)
            .text(10, 63, 164, state -> Component.translatable("gui.miztinker.upchuck.damage", HudNumbers.format(Math.min(Float.MAX_VALUE, state.units * 0.1))), 0xE5F5DF, false)
            .bar(10, 77, 164, 2, state -> 1 - Math.exp(-state.units / 100), 0xFF26391D, State::accent)
            .build();

    private UpchuckHud() {}

    private record State(double units, int absorptionTicks, int cooldownTicks) {
        int accent() { return absorptionTicks > 0 ? 0xFFCDFF66 : 0xFF76E52B; }
        Component status() {
            return absorptionTicks > 0
                    ? Component.translatable("gui.miztinker.upchuck.absorbing", HudNumbers.format(absorptionTicks / 20.0))
                    : cooldownTicks > 0
                    ? Component.translatable("gui.miztinker.upchuck.cooldown", HudNumbers.format(cooldownTicks / 20.0))
                    : Component.translatable("gui.miztinker.upchuck.ready");
        }
    }
}
