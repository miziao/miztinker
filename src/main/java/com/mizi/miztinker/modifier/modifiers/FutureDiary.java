package com.mizi.miztinker.modifier.modifiers;

import com.mizi.miztinker.util.FutureDiaryCombat;
import com.mizi.miztinker.util.FutureDiaryRules;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.armor.DamageBlockModifierHook;
import slimeknights.tconstruct.library.modifiers.impl.NoLevelsModifier;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.context.EquipmentContext;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

import java.util.Map;
import java.util.WeakHashMap;

public class FutureDiary extends NoLevelsModifier implements DamageBlockModifierHook {
    private static final Map<ServerPlayer, String> LAST_BLOCKED = new WeakHashMap<>();

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.DAMAGE_BLOCK);
    }

    @Override
    public boolean isDamageBlocked(IToolStackView tool, ModifierEntry entry, EquipmentContext context,
                                   EquipmentSlot slot, DamageSource source, float amount) {
        if (!(context.getEntity() instanceof ServerPlayer player) || slot != EquipmentSlot.OFFHAND
                || tool.isBroken() || amount <= 0 || !FutureDiaryCombat.isActive(player)) return false;

        String id = source.getMsgId();
        if (!id.equals(LAST_BLOCKED.get(player))) {
            player.sendSystemMessage(Component.translatable("message.miztinker.futurediary.prediction",
                    source.getLocalizedDeathMessage(player)).withStyle(ChatFormatting.AQUA));
            LAST_BLOCKED.put(player, id);
        }

        if (FutureDiaryRules.isDeadEndRoll(player.getRandom().nextFloat())) {
            tool.setDamage(tool.getStats().getInt(ToolStats.DURABILITY));
            ToolDamageUtil.breakTool(player.getOffhandItem());
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            player.sendSystemMessage(Component.translatable("message.miztinker.futurediary.dead_end")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            FutureDiaryCombat.killFromDeadEnd(player);
        } else {
            FutureDiaryCombat.dodge(player, source);
        }
        return true;
    }
}
