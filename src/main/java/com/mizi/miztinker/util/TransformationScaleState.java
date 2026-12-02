package com.mizi.miztinker.util;

import net.minecraft.nbt.CompoundTag;
import virtuoel.pehkui.api.ScaleData;


/** Shared ownership and save recovery for equipment transformations which change body size. */
public final class TransformationScaleState {
    public static final TransformationScaleState ULTRAMAN = new TransformationScaleState("ultraman", 7.0F);
    public static final TransformationScaleState GREY_MATTER = new TransformationScaleState("grey_matter", 0.1F);
    public static final TransformationScaleState UPCHUCK = new TransformationScaleState("upchuck", 0.5F);

    private final String ORIGINAL_SCALE;
    private final String ORIGINAL_DELAY;
    private final String RESTORING;
    private final String RECOVERY_VERSION;
    private final float multiplier;
    private static final int TRANSITION_TICKS = 20;

    private TransformationScaleState(String name, float multiplier) {
        String prefix = "miztinker:" + name;
        ORIGINAL_SCALE = prefix + "_original_scale";
        ORIGINAL_DELAY = prefix + "_original_scale_delay";
        RESTORING = prefix + "_restoring_scale";
        RECOVERY_VERSION = prefix + "_scale_recovery_version";
        this.multiplier = multiplier;
    }

    public float multiplier() { return multiplier; }

    public boolean hasSavedState(CompoundTag tag) {
        return tag.contains(ORIGINAL_SCALE) || tag.contains(ORIGINAL_DELAY) || tag.getBoolean(RESTORING);
    }

    public void begin(CompoundTag tag, ScaleData scale) {
        float original = hasSavedState(tag) ? originalScale(tag, scale) : scale.getTargetScale();
        if (!Float.isFinite(original) || original <= 0) original = 1.0F;
        tag.putFloat(ORIGINAL_SCALE, original);
        if (!tag.contains(ORIGINAL_DELAY)) tag.putInt(ORIGINAL_DELAY, scale.getScaleTickDelay());
        tag.putInt(RECOVERY_VERSION, 1);
        tag.remove(RESTORING);
        scale.setScaleTickDelay(TRANSITION_TICKS);
        scale.setTargetScale(original * multiplier);
    }

    public void restore(CompoundTag tag, ScaleData scale, boolean immediate) {
        float original = originalScale(tag, scale);
        tag.putFloat(ORIGINAL_SCALE, original);
        if (!tag.contains(ORIGINAL_DELAY)) tag.putInt(ORIGINAL_DELAY, scale.getScaleTickDelay());
        tag.putInt(RECOVERY_VERSION, 1);
        if (immediate) {
            finish(tag, scale);
        } else {
            if (!tag.getBoolean(RESTORING) || scale.getTargetScale() != original) {
                tag.putBoolean(RESTORING, true);
                scale.setScaleTickDelay(TRANSITION_TICKS);
                scale.setTargetScale(original);
            }
            if (scale.getBaseScale() == original && scale.getPrevBaseScale() == original) finish(tag, scale);
        }
    }

    public boolean repairLegacyOrphan(CompoundTag tag, ScaleData scale) {
        if (tag.getInt(RECOVERY_VERSION) >= 1) return false;
        tag.putInt(RECOVERY_VERSION, 1);
        if (!hasSavedState(tag) && scale.getBaseScale() == multiplier && scale.getTargetScale() == multiplier) {
            restore(tag, scale, true);
            return true;
        }
        return false;
    }

    private float originalScale(CompoundTag tag, ScaleData scale) {
        float original = tag.getFloat(ORIGINAL_SCALE);
        if (Float.isFinite(original) && original > 0) return original;
        if (tag.contains(ORIGINAL_DELAY) && scale.getTargetScale() != scale.getBaseScale()) {
            original = scale.getTargetScale();
            if (Float.isFinite(original) && original > 0) return original;
        }
        return 1.0F;
    }

    private void finish(CompoundTag tag, ScaleData scale) {
        float original = tag.getFloat(ORIGINAL_SCALE);
        scale.setScale(original);
        scale.setScale(original);
        scale.setScaleTickDelay(tag.getInt(ORIGINAL_DELAY));
        tag.remove(ORIGINAL_SCALE);
        tag.remove(ORIGINAL_DELAY);
        tag.remove(RESTORING);
    }

    public static float rescaleHealth(float health, float oldMax, float newMax) {
        if (!Float.isFinite(health) || !Float.isFinite(newMax) || health <= 0 || newMax <= 0) return 0;
        if (!Float.isFinite(oldMax) || oldMax <= 0) return Math.min(health, newMax);
        return Math.min(newMax, Math.max(0, health / oldMax) * newMax);
    }
}
