package com.mizi.miztinker.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/** Declarative shapes and values in panel-local coordinates; null data hides the entire panel. */
public final class HudPanel<S> {
    @FunctionalInterface
    private interface Element<S> { void draw(GuiGraphics graphics, Minecraft minecraft, S state); }

    final HudLayout.Spec layout;
    private final Function<Minecraft, S> source;
    private final List<Element<S>> elements;
    private final List<Element<S>> screenEffects;

    private HudPanel(Builder<S> builder) {
        layout = new HudLayout.Spec(builder.anchor, builder.width, builder.height, builder.marginX, builder.marginY, builder.scale);
        source = builder.source;
        elements = List.copyOf(builder.elements);
        screenEffects = List.copyOf(builder.screenEffects);
    }

    public static <S> Builder<S> builder(int width, int height, Function<Minecraft, S> source) {
        return new Builder<>(width, height, source);
    }

    Frame<S> prepare(Minecraft minecraft) {
        S state = source.apply(minecraft);
        return state == null ? null : new Frame<>(this, state);
    }

    record Frame<S>(HudPanel<S> panel, S state) {
        void draw(GuiGraphics graphics, Minecraft minecraft, HudLayout.Bounds bounds) {
            panel.screenEffects.forEach(element -> element.draw(graphics, minecraft, state));
            var pose = graphics.pose();
            pose.pushPose();
            try {
                pose.translate(bounds.x(), bounds.y(), 0);
                pose.scale(bounds.scale(), bounds.scale(), 1);
                panel.elements.forEach(element -> element.draw(graphics, minecraft, state));
            } finally { pose.popPose(); }
        }
    }

    public static final class Builder<S> {
        private final int width, height;
        private final Function<Minecraft, S> source;
        private final List<Element<S>> elements = new ArrayList<>(), screenEffects = new ArrayList<>();
        private HudLayout.Anchor anchor = HudLayout.Anchor.TOP_LEFT;
        private int marginX = 12, marginY = 12;
        private float scale = 1;

        private Builder(int width, int height, Function<Minecraft, S> source) {
            this.width = width; this.height = height; this.source = java.util.Objects.requireNonNull(source);
        }

        public Builder<S> anchor(HudLayout.Anchor anchor) { this.anchor = anchor; return this; }
        public Builder<S> margin(int x, int y) { marginX = x; marginY = y; return this; }
        public Builder<S> scale(float scale) { this.scale = scale; return this; }

        public Builder<S> rect(int x, int y, int width, int height, int color) {
            return rect(x, y, width, height, state -> color);
        }

        public Builder<S> rect(int x, int y, int width, int height, ToIntFunction<S> color) {
            elements.add((graphics, minecraft, state) -> graphics.fill(x, y, x + width, y + height, color.applyAsInt(state)));
            return this;
        }

        /** Long translations and large numbers fit their allotted line instead of overflowing. */
        public Builder<S> text(int x, int y, int maxWidth, Function<S, Component> value, int color, boolean shadow) {
            return text(x, y, maxWidth, value, state -> color, shadow);
        }

        public Builder<S> text(int x, int y, int maxWidth, Function<S, Component> value, ToIntFunction<S> color, boolean shadow) {
            if (maxWidth <= 0) throw new IllegalArgumentException("Invalid HUD text width");
            elements.add((graphics, minecraft, state) -> {
                Component text = value.apply(state);
                float fit = textScale(minecraft.font.width(text), maxWidth);
                var pose = graphics.pose();
                pose.pushPose();
                try {
                    pose.translate(x, y, 0);
                    pose.scale(fit, fit, 1);
                    graphics.drawString(minecraft.font, text, 0, 0, color.applyAsInt(state), shadow);
                } finally { pose.popPose(); }
            });
            return this;
        }

        public Builder<S> bar(int x, int y, int width, int height, ToDoubleFunction<S> value,
                             int background, ToIntFunction<S> color) {
            return bar(x, y, width, height, value, background, color, state -> 0);
        }

        public Builder<S> bar(int x, int y, int width, int height, ToDoubleFunction<S> value,
                             int background, ToIntFunction<S> color, ToIntFunction<S> highlight) {
            elements.add((graphics, minecraft, state) -> {
                graphics.fill(x, y, x + width, y + height, background);
                int fill = (int) (width * fraction(value.applyAsDouble(state)));
                if (fill <= 0) return;
                graphics.fill(x, y, x + fill, y + height, color.applyAsInt(state));
                int glow = highlight.applyAsInt(state);
                if ((glow >>> 24) != 0) graphics.fill(x, y, x + fill, y + 1, glow);
            });
            return this;
        }

        public Builder<S> hourglass(int x, int y, int size, int background, ToIntFunction<S> color) {
            rect(x, y, size, size, background);
            elements.add((graphics, minecraft, state) -> {
                int center = x + size / 2, rows = size * 4 / 11, inset = (size - rows * 2) / 2;
                for (int row = 0; row < rows; row++) {
                    int half = rows - row, top = y + inset + row, bottom = y + size - inset - row - 1;
                    graphics.fill(center - half, top, center + half, top + 1, color.applyAsInt(state));
                    graphics.fill(center - half, bottom, center + half, bottom + 1, color.applyAsInt(state));
                }
            });
            return this;
        }

        /** Draw a whole texture; the shared panel transform also scales images. */
        public Builder<S> image(int x, int y, int width, int height, ResourceLocation texture) {
            elements.add((graphics, minecraft, state) -> graphics.blit(texture, x, y, 0, 0, width, height, width, height));
            return this;
        }

        public Builder<S> screenBands(int thickness, ToIntFunction<S> color) {
            screenEffects.add((graphics, minecraft, state) -> {
                int value = color.applyAsInt(state);
                if ((value >>> 24) == 0) return;
                graphics.fill(0, 0, graphics.guiWidth(), thickness, value);
                graphics.fill(0, graphics.guiHeight() - thickness, graphics.guiWidth(), graphics.guiHeight(), value);
            });
            return this;
        }

        public HudPanel<S> build() { return new HudPanel<>(this); }
    }

    public static float textScale(int textWidth, int available) {
        return textWidth <= 0 ? 1 : Math.min(1, (float) available / textWidth);
    }

    public static double fraction(double value) { return Double.isNaN(value) ? 0 : Math.max(0, Math.min(1, value)); }
}
