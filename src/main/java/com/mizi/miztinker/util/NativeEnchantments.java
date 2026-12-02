package com.mizi.miztinker.util;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import javax.annotation.Nullable;

/** Restore native enchantment entry points skipped by tool-specific combat and durability code. */
public final class NativeEnchantments {
    private static final ThreadLocal<Boolean> RUNNING_CALLBACKS = ThreadLocal.withInitial(() -> false);
    private static final ThreadLocal<RandomSource> RANDOM = ThreadLocal.withInitial(RandomSource::create);
    private NativeEnchantments() {}

    static boolean isRunningCallbacks() { return RUNNING_CALLBACKS.get(); }

    public static ItemStack sourceStack(IToolStackView tool, ToolAttackContext context) {
        ItemStack held = context.getAttacker().getItemBySlot(context.getSlotType());
        if (tool instanceof ToolStack stack) {
            ItemStack view = stack.createStack();
            return ItemStack.isSameItemSameTags(held, view) ? held : view;
        }
        return held.getItem() == tool.getItem() ? held : ItemStack.EMPTY;
    }

    public static float damageBonus(ItemStack stack, MobType target) {
        if (stack.isEmpty() || stack.getEnchantmentTags().isEmpty()) return 0;
        float bonus = 0;
        // Real NBT only: virtual enchants from native modifiers already have their own behavior.
        for (var entry : EnchantmentHelper.getEnchantments(stack).entrySet()) {
            if (entry.getValue() > 0) bonus += entry.getKey().getDamageBonus(entry.getValue(), target, stack);
        }
        return bonus;
    }

    public static float addMeleeDamage(float damage, IToolStackView tool, ToolAttackContext context) {
        LivingEntity target = context.getLivingTarget();
        float bonus = damageBonus(sourceStack(tool, context), target == null ? MobType.UNDEFINED : target.getMobType());
        // Added before TConstruct's positive-damage check; its later cooldown scaling must leave this bonus linear.
        float cooldown = context.getCooldown();
        float toolScale = cooldown < 1 ? 0.2F + cooldown * cooldown * 0.8F : 1;
        return damage + bonus * cooldown / toolScale;
    }

    public static void afterMeleeHit(IToolStackView tool, ToolAttackContext context) {
        if (RUNNING_CALLBACKS.get()) return;
        RUNNING_CALLBACKS.set(true);
        try {
            LivingEntity attacker = context.getAttacker();
            ItemStack source = sourceStack(tool, context);
            // Match vanilla's equipment traversal, but use the actual attacking tool for its source slot.
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack equipped = slot == context.getSlotType() ? source : attacker.getItemBySlot(slot);
                if (equipped.isEmpty() || equipped.getEnchantmentTags().isEmpty()) continue;
                for (var entry : EnchantmentHelper.getEnchantments(equipped).entrySet()) {
                    if (entry.getValue() > 0) entry.getKey().doPostAttack(attacker, context.getTarget(), entry.getValue());
                }
            }
        } finally {
            RUNNING_CALLBACKS.remove();
        }
    }

    public static int reduceDurability(IToolStackView tool, int amount, @Nullable LivingEntity holder, @Nullable ItemStack stack) {
        if ((stack == null || stack.isEmpty()) && tool instanceof ToolStack actual) stack = actual.createStack();
        return stack == null ? amount : reduceDurability(stack, amount, tool.getCurrentDurability(), holder == null ? RANDOM.get() : holder.getRandom());
    }

    public static int reduceDurability(ItemStack stack, int amount, int remaining, RandomSource random) {
        if (amount <= 0 || stack.isEmpty() || !stack.isDamageableItem()) return amount;
        if (remaining <= 0) return 0;
        // Let the actual item's vanilla wear path read NBT and run its own rules on an isolated copy.
        // Apply the resulting loss to the real tool only once, through TConstruct's normal damage path.
        ItemStack probe = stack.copy();
        // The modifier wear hooks already ran; keep their resulting stats but do not replay virtual enchantments.
        probe.getOrCreateTag().remove(ToolStack.TAG_MODIFIERS);
        if (!probe.isDamageableItem()) return amount;
        int consumed = 0;
        while (amount > 0 && consumed < remaining && probe.isDamageableItem()) {
            int batch = Math.min(amount, Math.min(256, remaining - consumed));
            int before = probe.getDamageValue();
            probe.hurt(batch, random, null);
            consumed += Math.max(0, probe.getDamageValue() - before);
            amount -= batch;
        }
        return consumed;
    }
}
