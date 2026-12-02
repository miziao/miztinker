package com.mizi.miztinker.client.hud;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;

/** Layout uses GUI coordinates, after Minecraft has applied the player's GUI scale. */
public final class HudLayout {
    private static final float GAP = 6;

    public enum Anchor {
        TOP_LEFT(0, 0, "left-up", "左上"), TOP_CENTER(1, 0, "up", "上"), TOP_RIGHT(2, 0, "right-up", "右上"),
        CENTER_LEFT(0, 1, "left", "左"), CENTER(1, 1, "center", "中间"), CENTER_RIGHT(2, 1, "right", "右"),
        BOTTOM_LEFT(0, 2, "left-down", "左下"), BOTTOM_CENTER(1, 2, "down", "下"), BOTTOM_RIGHT(2, 2, "right-down", "右下");

        final int column, row;
        private final String configName, label;
        Anchor(int column, int row, String configName, String label) {
            this.column = column; this.row = row; this.configName = configName; this.label = label;
        }
        public String configName() { return configName; }
        public String label() { return label; }

        /** Config values use the documented English names; labels are only for explanatory comments. */
        public static Anchor fromConfig(String name) {
            if (name == null) return null;
            String normalized = name.trim().toLowerCase(Locale.ROOT);
            for (Anchor anchor : values()) {
                if (anchor.configName.equals(normalized)) return anchor;
            }
            return null;
        }
    }

    public record Spec(Anchor anchor, int width, int height, int marginX, int marginY, float scale) {
        public Spec {
            if (anchor == null || width <= 0 || height <= 0 || marginX < 0 || marginY < 0
                    || !Float.isFinite(scale) || scale <= 0 || !Float.isFinite(width * scale)
                    || !Float.isFinite(height * scale)) throw new IllegalArgumentException("Invalid HUD layout");
        }
        public Spec withAnchor(Anchor target) {
            return anchor == target ? this : new Spec(target, width, height, marginX, marginY, scale);
        }
    }

    public record Bounds(float x, float y, float width, float height, float scale) {}

    private static final class Group {
        final List<Integer> indices = new ArrayList<>();
        float width, height;
        int marginX, marginY;
    }

    private HudLayout() {}

    /** Same-anchor panels stack; crowded screens shrink the whole set without moving its anchors. */
    public static List<Bounds> arrange(int screenWidth, int screenHeight, List<Spec> specs) {
        if (screenWidth <= 0 || screenHeight <= 0) throw new IllegalArgumentException("Invalid GUI size");
        if (specs.isEmpty()) return List.of();
        var groups = new EnumMap<Anchor, Group>(Anchor.class);
        int marginX = 0, marginY = 0;
        for (int i = 0; i < specs.size(); i++) {
            Spec spec = specs.get(i);
            Group group = groups.computeIfAbsent(spec.anchor, key -> new Group());
            if (!group.indices.isEmpty()) group.height += GAP;
            group.indices.add(i);
            group.width = Math.max(group.width, spec.width * spec.scale);
            group.height += spec.height * spec.scale;
            group.marginX = Math.max(group.marginX, spec.marginX);
            group.marginY = Math.max(group.marginY, spec.marginY);
            marginX = Math.max(marginX, spec.marginX);
            marginY = Math.max(marginY, spec.marginY);
        }
        float[] columns = new float[3], rows = new float[3];
        groups.forEach((anchor, group) -> {
            columns[anchor.column] = Math.max(columns[anchor.column], group.width);
            rows[anchor.row] = Math.max(rows[anchor.row], group.height);
        });
        float padX = Math.min(marginX, (screenWidth - 1) / 2F);
        float padY = Math.min(marginY, (screenHeight - 1) / 2F);
        float fit = Math.min(1, Math.min((screenWidth - 2 * padX) / required(columns),
                (screenHeight - 2 * padY) / required(rows)));
        Bounds[] result = new Bounds[specs.size()];
        groups.forEach((anchor, group) -> {
            float x = origin(screenWidth, group.width * fit, Math.min(group.marginX, padX), anchor.column);
            float y = origin(screenHeight, group.height * fit, Math.min(group.marginY, padY), anchor.row);
            float offset = 0;
            for (int index : group.indices) {
                Spec spec = specs.get(index);
                float scale = spec.scale * fit, width = spec.width * scale, height = spec.height * scale;
                float itemY = anchor.row == 2 ? group.height * fit - offset - height : offset;
                result[index] = new Bounds(x + (group.width * fit - width) * anchor.column / 2,
                        y + itemY, width, height, scale);
                offset += height + GAP * fit;
            }
        });
        return List.of(result);
    }

    private static float origin(float screen, float size, float margin, int alignment) {
        return margin + (screen - 2 * margin - size) * alignment / 2;
    }

    private static float required(float[] lanes) {
        float edges = lanes[0] + lanes[2] + (lanes[0] > 0 && lanes[2] > 0 ? GAP : 0);
        // A centered panel must fit beside the wider edge, while staying truly centered.
        float centered = lanes[1] + (Math.max(lanes[0], lanes[2]) > 0
                ? 2 * (Math.max(lanes[0], lanes[2]) + GAP) : 0);
        return Math.max(edges, lanes[1] > 0 ? centered : 0);
    }
}
