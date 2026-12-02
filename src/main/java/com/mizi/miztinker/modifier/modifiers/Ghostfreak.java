package com.mizi.miztinker.modifier.modifiers;

import com.mizi.miztinker.modifier.hook.FlightModifierHook;
import com.mizi.miztinker.modifier.hook.MiztinkerHooks;
import com.mizi.miztinker.util.GhostfreakState;
import com.mizi.miztinker.util.WatchTransformation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.hook.armor.DamageBlockModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.armor.EquipmentChangeModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.interaction.SlotStackModifierHook;
import slimeknights.tconstruct.library.modifiers.impl.NoLevelsModifier;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.context.EquipmentChangeContext;
import slimeknights.tconstruct.library.tools.context.EquipmentContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

public class Ghostfreak extends NoLevelsModifier implements SlotStackModifierHook,
        EquipmentChangeModifierHook, DamageBlockModifierHook {
    public static final ModifierId ID = new ModifierId("miztinker", "ghostfreak");

    @Override
    protected void registerHooks(ModuleHookMap.Builder builder) {
        builder.addHook(this, ModifierHooks.SLOT_STACK, ModifierHooks.EQUIPMENT_CHANGE, ModifierHooks.DAMAGE_BLOCK);
        builder.addHook((FlightModifierHook) (tool, entry, player, slot) ->
                slot.getType() == EquipmentSlot.Type.HAND && GhostfreakState.isEffective(player), MiztinkerHooks.FLIGHT);
    }

    @Override
    public boolean overrideOtherStackedOnMe(IToolStackView tool, ModifierEntry entry, ItemStack held,
                                           Slot slot, Player player, SlotAccess access) {
        return WatchTransformation.start(tool, entry, held, slot, player, serverPlayer -> {
            boolean enabled = !GhostfreakState.isEnabled(serverPlayer);
            GhostfreakState.setEnabled(serverPlayer, enabled);
            serverPlayer.displayClientMessage(Component.translatable(enabled
                    ? "message.miztinker.ghostfreak.enabled" : "message.miztinker.transformation.disabled"), true);
            serverPlayer.level().playSound(null, serverPlayer.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, 1);
        });
    }

    @Override
    public boolean isDamageBlocked(IToolStackView tool, ModifierEntry entry, EquipmentContext context,
                                   EquipmentSlot slot, DamageSource source, float damage) {
        return slot.getType() == EquipmentSlot.Type.HAND && context.getEntity() instanceof ServerPlayer player
                && GhostfreakState.isEffective(player);
    }

    @Override
    public void onUnequip(IToolStackView tool, ModifierEntry entry, EquipmentChangeContext context) {
        if (context.getChangedSlot().getType() == EquipmentSlot.Type.HAND
                && context.getEntity() instanceof ServerPlayer player && !GhostfreakState.hasWatch(player)) {
            GhostfreakState.setEnabled(player, false);
        }
    }

    @Override
    public int getPriority() { return Integer.MAX_VALUE; }
}
