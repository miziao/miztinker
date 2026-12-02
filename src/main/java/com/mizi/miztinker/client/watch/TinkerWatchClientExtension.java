package com.mizi.miztinker.client.watch;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.client.item.ModifiableItemClientExtension;

public final class TinkerWatchClientExtension extends ModifiableItemClientExtension {
    public static final TinkerWatchClientExtension INSTANCE = new TinkerWatchClientExtension();
    private TinkerWatchClientExtension() {}
    @Override public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return HumanoidModel.ArmPose.EMPTY;
    }
}
