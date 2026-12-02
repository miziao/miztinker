package com.mizi.miztinker.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;

public final class BiggerItemScaling {
    private static final ModifierId MODIFIER_ID = new ModifierId("miztinker", "bigger");

    private BiggerItemScaling() {}

    public static float scaleForLevel(int level) {
        return level > 0 ? level * 1.5F : 1.0F;
    }

    public static boolean shouldScale(ItemDisplayContext context) {
        return switch (context) {
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND,
                    THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND, GROUND, FIXED -> true;
            default -> false;
        };
    }

    public static void apply(ItemStack stack, ItemDisplayContext context, PoseStack poses) {
        if (!shouldScale(context)) return;
        applyLevel(poses, ModifierUtil.getModifierLevel(stack, MODIFIER_ID), context);
    }

    /** Called inside ItemRenderer's own pushed pose, before its model-centering translation. */
    public static void applyLevel(PoseStack poses, int level, ItemDisplayContext context) {
        if (!shouldScale(context)) return;
        float scale = scaleForLevel(level);
        if (scale != 1.0F) poses.scale(scale, scale, scale);
    }
}
