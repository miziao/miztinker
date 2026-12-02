package com.mizi.miztinker.client;

import com.mojang.datafixers.util.Either;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.Optional;
import java.util.Set;

import static com.mizi.miztinker.miztinker.MODID;

/** Colors rainbow-material tool and trait names at render time, independently of the tooltip key. */
@Mod.EventBusSubscriber(modid = MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RainbowToolTooltip {
    private static final MaterialId RAINBOW_MATERIAL = new MaterialId(MODID, "rainbow_material");
    private static final Set<String> RAINBOW_MODIFIER_KEYS = Set.of(
            "modifier.miztinker.color", "modifier.miztinker.color1");
    private static final long COLOR_CYCLE_MILLIS = 6000;

    private RainbowToolTooltip() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTooltip(RenderTooltipEvent.GatherComponents event) {
        if (event.getTooltipElements().isEmpty() || !hasRainbowMaterial(event.getItemStack())) {
            return;
        }

        // GatherComponents runs for each rendered tooltip, even when its text was cached.
        // Apply before Forge measures and wraps the text. Match trait translation keys
        // so changing language or wrapping names with advanced IDs keeps working.
        long time = Util.getMillis();
        var elements = event.getTooltipElements();
        for (int i = 0; i < elements.size(); i++) {
            FormattedText text = elements.get(i).left().orElse(null);
            if (text == null) {
                continue;
            }
            if (i == 0) {
                elements.set(i, Either.left(colorName(text, time)));
            } else if (text instanceof Component component) {
                Component colored = colorModifierNames(component, time);
                if (colored != component) {
                    elements.set(i, Either.left(colored));
                }
            }
        }
    }

    /** Applies the same animated colors to the selected-item HUD name. */
    public static Component colorToolName(ItemStack stack, Component name) {
        return hasRainbowMaterial(stack) ? colorName(name, Util.getMillis()) : name;
    }

    private static boolean hasRainbowMaterial(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(TinkerTags.Items.MODIFIABLE)) {
            return false;
        }
        for (MaterialVariant material : ToolStack.from(stack).getMaterials()) {
            if (RAINBOW_MATERIAL.equals(material.getId())) {
                return true;
            }
        }
        return false;
    }

    private static Component colorModifierNames(Component component, long timeMillis) {
        MutableComponent result = component.plainCopy();
        boolean changed = false;
        if (component.getContents() instanceof TranslatableContents translated) {
            if (RAINBOW_MODIFIER_KEYS.contains(translated.getKey())) {
                return colorName(component, timeMillis);
            }

            // Modifier names may be translation arguments in level/advanced-ID lines.
            Object[] arguments = translated.getArgs().clone();
            for (int i = 0; i < arguments.length; i++) {
                if (arguments[i] instanceof Component argument) {
                    Component colored = colorModifierNames(argument, timeMillis);
                    if (colored != argument) {
                        arguments[i] = colored;
                        changed = true;
                    }
                }
            }
            if (changed) {
                result = Component.translatableWithFallback(translated.getKey(), translated.getFallback(), arguments);
            }
        }
        result.setStyle(component.getStyle());
        for (Component sibling : component.getSiblings()) {
            Component colored = colorModifierNames(sibling, timeMillis);
            result.append(colored);
            changed |= colored != sibling;
        }
        // Keep cached modifier names intact; only the current tooltip gets recolored.
        return changed ? result : component;
    }

    private static Component colorName(FormattedText name, long timeMillis) {
        MutableComponent colored = Component.empty();
        float baseHue = (timeMillis % COLOR_CYCLE_MILLIS) / (float) COLOR_CYCLE_MILLIS;
        int[] index = {0};
        name.<Void>visit((style, text) -> {
            for (int offset = 0; offset < text.length();) {
                int codePoint = text.codePointAt(offset);
                float hue = (baseHue + index[0]++ * 0.08F) % 1.0F;
                colored.append(Component.literal(new String(Character.toChars(codePoint)))
                        .setStyle(style.withColor(Mth.hsvToRgb(hue, 0.85F, 1.0F))));
                offset += Character.charCount(codePoint);
            }
            return Optional.empty();
        }, Style.EMPTY);
        return colored;
    }
}
