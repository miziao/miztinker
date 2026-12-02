package com.mizi.miztinker.client;

import com.mizi.miztinker.item.tool.moms_knife;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.client.item.ModifiableItemClientExtension;

/** Mom's Knife points along the view instead of using the ordinary sword pose. */
public final class MomsKnifeClientExtension extends ModifiableItemClientExtension {
    public static final MomsKnifeClientExtension INSTANCE = new MomsKnifeClientExtension();

    private MomsKnifeClientExtension() {}

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        // Do not extend ArmPose after vanilla or another mod has initialized its switch tables.
        return HumanoidModel.ArmPose.ITEM;
    }

    /** Applied after the ordinary model animation, without registering an enum value. */
    public static void applyArmPose(HumanoidModel<?> model, LivingEntity entity) {
        if (entity.isUsingItem() || entity.isAutoSpinAttack()
                || model.rightArmPose.isTwoHanded() || model.leftArmPose.isTwoHanded()) return;
        HumanoidArm main = entity.getMainArm();
        if (entity.getMainHandItem().getItem() instanceof moms_knife) pointArm(model, main);
        if (entity.getOffhandItem().getItem() instanceof moms_knife) pointArm(model, main.getOpposite());
    }

    static void pointArm(HumanoidModel<?> model, HumanoidArm arm) {
        ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        // Crouching and idle motion have already been applied at this point.
        part.xRot = -Mth.HALF_PI + model.head.xRot;
        part.yRot = model.head.yRot;
        part.zRot = 0.0F;
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack poses, LocalPlayer player, HumanoidArm arm,
                                           ItemStack stack, float partialTick, float equipProgress, float swingProgress) {
        InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        if ((player.isUsingItem() && player.getUsedItemHand() == hand) || player.isAutoSpinAttack()) {
            return super.applyForgeHandTransform(poses, player, arm, stack, partialTick, equipProgress, swingProgress);
        }

        // The model supplies the forward rotation; avoid vanilla's sideways sword swing.
        poses.translate(arm == HumanoidArm.RIGHT ? 0.5F : -0.5F, -0.35F - equipProgress * 0.6F, -0.65F);
        return true;
    }
}
