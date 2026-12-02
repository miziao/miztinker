package com.mizi.miztinker.modifier.modifiers;

import com.mizi.miztinker.util.SlotMachineRules;
import com.mizi.miztinker.util.SlotMachineState;
import com.mizi.miztinker.util.SlotMachineCombat;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.hook.armor.DamageBlockModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.armor.OnAttackedModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.behavior.EnchantmentModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.combat.ArmorLootingModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.combat.LootingModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.interaction.InventoryTickModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.mining.HarvestEnchantmentsModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.tools.context.EquipmentContext;
import slimeknights.tconstruct.library.tools.context.LootingContext;
import slimeknights.tconstruct.library.tools.context.ToolHarvestContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

import java.util.List;
import java.util.Map;

public class SlotMachine extends Modifier implements InventoryTickModifierHook, DamageBlockModifierHook,
        OnAttackedModifierHook, EnchantmentModifierHook, LootingModifierHook, ArmorLootingModifierHook, HarvestEnchantmentsModifierHook {
    public static final ModifierId ID = new ModifierId("miztinker", "slot_machine");

    @Override
    protected void registerHooks(ModuleHookMap.Builder builder) {
        builder.addHook(this, ModifierHooks.INVENTORY_TICK, ModifierHooks.DAMAGE_BLOCK, ModifierHooks.ON_ATTACKED, ModifierHooks.ENCHANTMENTS,
                ModifierHooks.WEAPON_LOOTING, ModifierHooks.ARMOR_LOOTING, ModifierHooks.HARVEST_ENCHANTMENTS);
    }

    public static boolean isHand(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND;
    }

    public static List<SlotMachineRules.Result> results(IToolStackView tool) {
        return tool.isBroken() ? List.of() : SlotMachineState.results(tool.getPersistentData(), tool.getModifierLevel(ID));
    }

    public static int luck(IToolStackView tool) {
        long total = 0;
        for (SlotMachineRules.Result result : results(tool)) total += result.luckLevel();
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    private static int addLuck(int original, int bonus) {
        return (int) Math.min(Integer.MAX_VALUE, (long) original + bonus);
    }

    @Override
    public void onInventoryTick(IToolStackView tool, ModifierEntry entry, Level world, LivingEntity holder,
                                int itemSlot, boolean isSelected, boolean isCorrectSlot, ItemStack stack) {
        if (world.isClientSide) return;
        boolean changed = SlotMachineState.ensureDraws(tool.getPersistentData(), entry.getLevel(), world.random::nextInt);
        List<SlotMachineRules.Result> results = SlotMachineState.results(tool.getPersistentData(), entry.getLevel());
        if (results.stream().anyMatch(SlotMachineRules.Result::destroysTool)) {
            stack.setCount(0);
            if (holder instanceof Player player) {
                player.getInventory().setChanged();
                player.containerMenu.broadcastChanges();
                player.displayClientMessage(Component.translatable("message.miztinker.slot_machine.destroyed"), true);
            }
            return;
        }
        if (!tool.isBroken() && holder.isAlive()
                && (stack == holder.getMainHandItem() || stack == holder.getOffhandItem())) {
            float healing = 0;
            for (SlotMachineRules.Result result : results) healing += result.tickHealing();
            if (healing > 0) holder.heal(healing);
        }
        if (changed && holder instanceof Player player) {
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        }
    }

    @Override
    public boolean isDamageBlocked(IToolStackView tool, ModifierEntry entry, EquipmentContext context,
                                    EquipmentSlot slot, DamageSource source, float amount) {
        if (!isHand(slot) || context.getLevel().isClientSide) return false;
        // DAMAGE_BLOCK runs before LivingHurtEvent, where sevens amplify the hit.
        // Compare against that same amplified value without applying it twice.
        float incoming = SlotMachineCombat.incomingDamage(context.getEntity(), source, amount);
        for (SlotMachineRules.Result result : results(tool)) {
            if (result.blocksDamage(context.getEntity().getMaxHealth(), incoming)) return true;
        }
        return false;
    }

    @Override
    public int updateEnchantmentLevel(IToolStackView tool, ModifierEntry entry, Enchantment enchantment, int level) {
        return enchantment == Enchantments.BLOCK_FORTUNE
                ? addLuck(level, luck(tool)) : level;
    }

    @Override
    public void updateEnchantments(IToolStackView tool, ModifierEntry entry, Map<Enchantment, Integer> enchantments) {
        int bonus = luck(tool);
        if (bonus > 0) {
            enchantments.put(Enchantments.BLOCK_FORTUNE, addLuck(enchantments.getOrDefault(Enchantments.BLOCK_FORTUNE, 0), bonus));
        }
    }

    @Override
    public int updateLooting(IToolStackView tool, ModifierEntry entry, LootingContext context, int looting) {
        // Projectiles use current held tools through ARMOR_LOOTING, rather than counting
        // both a projectile snapshot and the shooter's main hand.
        return isHand(context.getLootingSlot()) ? addLuck(looting, luck(tool)) : looting;
    }

    @Override
    public int updateArmorLooting(IToolStackView tool, ModifierEntry entry, LootingContext context,
                                  EquipmentContext equipment, EquipmentSlot slot, int looting) {
        return isHand(slot) ? addLuck(looting, luck(tool)) : looting;
    }

    @Override
    public void updateHarvestEnchantments(IToolStackView tool, ModifierEntry entry, ToolHarvestContext context,
                                          EquipmentContext equipment, EquipmentSlot slot, Map<Enchantment, Integer> enchantments) {
        if (slot == EquipmentSlot.OFFHAND) {
            int bonus = luck(tool);
            if (bonus > 0) enchantments.put(Enchantments.BLOCK_FORTUNE,
                    addLuck(enchantments.getOrDefault(Enchantments.BLOCK_FORTUNE, 0), bonus));
        }
    }

    @Override
    public void onAttacked(IToolStackView tool, ModifierEntry entry, EquipmentContext context, EquipmentSlot slot,
                            DamageSource source, float amount, boolean isDirectDamage) {
        if (isHand(slot) && amount > 0 && !context.getLevel().isClientSide) {
            SlotMachineCombat.retaliate(context.getEntity(), results(tool));
        }
    }
}
