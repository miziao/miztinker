package com.mizi.miztinker.util;

/** RGB tints a grayscale texture. Opacity applies to EACH entity, not the whole stack. */
public record LaserBeamStyle(int color, float opacity, float radius, int density, int fadeOutTicks) {
    public static final int MAX_DENSITY = 32;
    public static final float MAX_RADIUS = 16;
    public static final LaserBeamStyle DEFAULT = new LaserBeamStyle(0xFFFFFF, 0.35F, 0.25F, 1);

    public LaserBeamStyle(int color, float opacity, float radius, int density) {
        this(color, opacity, radius, density, 0);
    }

    public LaserBeamStyle {
        color &= 0xFFFFFF;
        opacity = Float.isFinite(opacity) ? Math.max(0, Math.min(1, opacity)) : 0;
        radius = Float.isFinite(radius) ? Math.max(0, Math.min(MAX_RADIUS, radius)) : 0;
        if (radius > 0) radius = Math.max(0.01F, radius);
        density = Math.max(0, Math.min(MAX_DENSITY, density));
        fadeOutTicks = Math.max(0, Math.min(LaserBeams.MAX_LIFETIME, fadeOutTicks));
    }

    public LaserBeamStyle withFadeOut(int ticks) {
        return new LaserBeamStyle(color, opacity, radius, density, ticks);
    }

    public LaserBeamStyle withRadius(float radius) {
        return new LaserBeamStyle(color, opacity, radius, density, fadeOutTicks);
    }

    public float opacityAt(float remainingTicks) {
        if (fadeOutTicks == 0) return opacity;
        float t = Float.isFinite(remainingTicks) ? Math.max(0, Math.min(1, remainingTicks / fadeOutTicks)) : 0;
        return opacity * t * t * (3 - 2 * t);
    }

    public boolean visible() {
        return opacity > 0 && radius > 0 && density > 0;
    }
}
