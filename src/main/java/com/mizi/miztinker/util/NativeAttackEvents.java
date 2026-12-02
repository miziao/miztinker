package com.mizi.miztinker.util;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/** Preserve player attack events for direct tool attacks which bypass Player.attack. */
public final class NativeAttackEvents {
    private static final ThreadLocal<Scope> ACTIVE = new ThreadLocal<>();
    private record Scope(Player player, Scope previous) {}

    private NativeAttackEvents() {}

    /** Includes vanilla's event dispatch and onLeftClickEntity, where TConstruct performs its attack. */
    public static boolean vanillaAttack(Player player, BooleanSupplier action) {
        Scope previous = ACTIVE.get();
        ACTIVE.set(new Scope(player, previous));
        try {
            return action.getAsBoolean();
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
    }

    public static boolean beforeToolAttack(IToolStackView tool, ToolAttackContext context) {
        return beforeToolAttack(tool, context, event -> MinecraftForge.EVENT_BUS.post(event));
    }

    static boolean beforeToolAttack(IToolStackView tool, ToolAttackContext context, Predicate<AttackEntityEvent> post) {
        Player player = context.getPlayerAttacker();
        if (!(player instanceof ServerPlayer) || context.getAttacker() != player
                || context.isProjectile() || context.isExtraAttack() || NativeEnchantments.isRunningCallbacks()) return true;
        for (Scope scope = ACTIVE.get(); scope != null; scope = scope.previous) {
            if (scope.player == player) return true;
        }
        EquipmentSlot slot = context.getSlotType();
        if (slot.getType() != EquipmentSlot.Type.HAND || tool.isBroken()) return true;
        var held = player.getItemBySlot(slot);
        if (held.isEmpty() || held.getItem() != tool.getItem()) return true;
        // Only post the missing event, not ForgeHooks.onPlayerAttackTarget: that would attack again via onLeftClickEntity.
        return vanillaAttack(player, () -> !post.test(new AttackEntityEvent(player, context.getTarget())));
    }
}
