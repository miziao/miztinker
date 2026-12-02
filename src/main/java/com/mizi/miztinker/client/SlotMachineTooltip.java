package com.mizi.miztinker.client;

import com.mizi.miztinker.modifier.modifiers.SlotMachine;
import com.mizi.miztinker.util.SlotMachineRules;
import com.mizi.miztinker.util.SlotMachineRules.Symbol;
import com.mizi.miztinker.util.SlotMachineState;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = "miztinker", value = Dist.CLIENT)
public final class SlotMachineTooltip {
    private SlotMachineTooltip() { }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        if (!event.getItemStack().is(TinkerTags.Items.MODIFIABLE)) return;
        ToolStack tool = ToolStack.from(event.getItemStack());
        int level = tool.getModifierLevel(SlotMachine.ID);
        if (level < 3) return;
        int index = Math.min(1, event.getToolTip().size());
        List<SlotMachineRules.Result> results = SlotMachineState.results(tool.getPersistentData(), level);
        for (SlotMachineRules.Result result : results) event.getToolTip().add(index++, format(result));
        if (results.isEmpty()) event.getToolTip().add(index,
                Component.translatable("tooltip.miztinker.slot_machine.pending").withStyle(ChatFormatting.GRAY));
    }

    public static Component format(SlotMachineRules.Result result) {
        List<Component> effects = new ArrayList<>();
        for (Symbol symbol : Symbol.values()) {
            int count = result.count(symbol);
            if (count == 0 || symbol == Symbol.SIX && count < 3) continue;
            String key = "tooltip.miztinker.slot_machine.effect.";
            MutableComponent effect = switch (symbol) {
                case CHERRY -> Component.translatable(key + "cherry." + count);
                case LEMON -> Component.translatable(key + "lemon." + count);
                case CLOVER -> Component.translatable(key + "clover", result.luckLevel());
                case BELL -> Component.translatable(key + "bell", count == 1 ? 3 : count == 2 ? 10 : 50);
                case DIAMOND -> Component.translatable(key + "diamond." + count);
                case TREASURE -> Component.translatable(key + "treasure", result.treasureChance());
                case SEVEN -> Component.translatable(key + "seven", result.damageMultiplier());
                case SIX -> Component.translatable(key + "six");
            };
            effects.add(effect.withStyle(style -> style.withColor(symbol.color())));
        }
        Component combined = effects.isEmpty() ? Component.translatable("tooltip.miztinker.slot_machine.none") : effects.get(0);
        for (int i = 1; i < effects.size(); i++) {
            combined = Component.translatable("tooltip.miztinker.slot_machine.join", combined, effects.get(i));
        }
        return Component.translatable("tooltip.miztinker.slot_machine.result", symbol(result.first()),
                symbol(result.second()), symbol(result.third()), combined).withStyle(ChatFormatting.GRAY);
    }

    private static Component symbol(Symbol symbol) {
        return Component.translatable(symbol.translationKey()).withStyle(style -> style.withColor(symbol.color()));
    }
}
