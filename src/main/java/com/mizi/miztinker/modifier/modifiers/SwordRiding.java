package com.mizi.miztinker.modifier.modifiers;

import com.mizi.miztinker.entity.MiztinkerEntityRegister;
import com.mizi.miztinker.entity.SwordRidingEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.interaction.GeneralInteractionModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.interaction.InteractionSource;
import slimeknights.tconstruct.library.modifiers.hook.interaction.UsingToolModifierHook;
import slimeknights.tconstruct.library.modifiers.impl.NoLevelsModifier;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

public class SwordRiding extends NoLevelsModifier implements GeneralInteractionModifierHook, UsingToolModifierHook {
    private static final int CHARGE_TICKS = 200;
    private static final int MAX_SUMMONS = 10;
    private static final String TOO_MANY_KEY = "modifier.miztinker.sword_riding.too_many";

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.GENERAL_INTERACT, ModifierHooks.TOOL_USING);
    }

    @Override
    public @NotNull InteractionResult onToolUse(IToolStackView tool, ModifierEntry modifier, Player player, InteractionHand hand, InteractionSource source) {
        if (source != InteractionSource.RIGHT_CLICK || tool.isBroken() || !tool.hasTag(TinkerTags.Items.MELEE)) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide && player instanceof ServerPlayer serverPlayer && countSummons(serverPlayer) >= MAX_SUMMONS) {
            player.displayClientMessage(Component.translatable(TOO_MANY_KEY, MAX_SUMMONS), true);
            return InteractionResult.FAIL;
        }

        GeneralInteractionModifierHook.startUsing(tool, modifier.getId(), player, hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public @NotNull UseAnim getUseAction(IToolStackView tool, ModifierEntry modifier) {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(IToolStackView tool, ModifierEntry modifier) {
        return CHARGE_TICKS;
    }

    @Override
    public void onUsingTick(IToolStackView tool, ModifierEntry modifier, LivingEntity entity, int useDuration, int timeLeft, ModifierEntry activeModifier) {
        if (!entity.level().isClientSide && entity.tickCount % 10 == 0) {
            entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.35F, 1.2F + entity.getRandom().nextFloat() * 0.4F);
        }
    }

    @Override
    public void onFinishUsing(IToolStackView tool, ModifierEntry modifier, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || tool.isBroken()) {
            GeneralInteractionModifierHook.finishUsing(tool);
            return;
        }
        if (countSummons(player) >= MAX_SUMMONS) {
            player.displayClientMessage(Component.translatable(TOO_MANY_KEY, MAX_SUMMONS), true);
            GeneralInteractionModifierHook.finishUsing(tool);
            return;
        }

        Vec3 look = player.getLookAngle().normalize();
        Vec3 pos = player.getEyePosition().add(look.scale(1.15D)).add(0.0D, -0.2D, 0.0D);
        SwordRidingEntity sword = new SwordRidingEntity(MiztinkerEntityRegister.sword_riding.get(), player.level());
        sword.setup(player, player.getItemInHand(player.getUsedItemHand()), pos);
        player.level().addFreshEntity(sword);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.6F);

        GeneralInteractionModifierHook.finishUsing(tool);
    }

    @Override
    public void onStoppedUsing(IToolStackView tool, ModifierEntry modifier, LivingEntity entity, int timeLeft) {
        GeneralInteractionModifierHook.finishUsing(tool);
    }

    public static int countSummons(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return 0;
        }

        int count = 0;
        for (Entity entity : serverLevel.getAllEntities()) {
            if (entity instanceof SwordRidingEntity sword && player.getUUID().equals(sword.getOwnerUUID())) {
                count++;
            }
        }
        return count;
    }
}
